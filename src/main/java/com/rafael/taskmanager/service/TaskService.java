package com.rafael.taskmanager.service;

import com.rafael.taskmanager.dto.TaskDTO.*;
import com.rafael.taskmanager.messaging.NotificacaoProducer;
import com.rafael.taskmanager.model.*;
import com.rafael.taskmanager.repository.*;
import com.rafael.taskmanager.security.JwtUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.*;
import org.springframework.security.authentication.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service @RequiredArgsConstructor @Slf4j
public class AuthService {
    private final UsuarioRepository usuarioRepo;
    private final PasswordEncoder encoder;
    private final AuthenticationManager authManager;
    private final JwtUtils jwtUtils;

    public LoginResponse login(LoginRequest req) {
        authManager.authenticate(new UsernamePasswordAuthenticationToken(req.getEmail(), req.getSenha()));
        Usuario u = usuarioRepo.findByEmail(req.getEmail()).orElseThrow();
        return new LoginResponse(jwtUtils.generate(u.getEmail(), u.getPerfil().name()), u.getNome(), u.getEmail(), u.getPerfil().name());
    }

    @Transactional
    public UsuarioResponse criarUsuario(UsuarioRequest req) {
        if (usuarioRepo.existsByEmail(req.getEmail())) throw new RuntimeException("Email já cadastrado");
        Usuario u = new Usuario();
        u.setNome(req.getNome()); u.setEmail(req.getEmail());
        u.setSenhaHash(encoder.encode(req.getSenha()));
        u.setPerfil(Usuario.Perfil.valueOf(req.getPerfil().toUpperCase()));
        return toUsuarioResponse(usuarioRepo.save(u));
    }

    public List<UsuarioResponse> listarUsuarios() {
        return usuarioRepo.findAll().stream().map(this::toUsuarioResponse).collect(Collectors.toList());
    }

    private UsuarioResponse toUsuarioResponse(Usuario u) {
        UsuarioResponse r = new UsuarioResponse();
        r.setId(u.getId()); r.setNome(u.getNome()); r.setEmail(u.getEmail());
        r.setPerfil(u.getPerfil().name()); r.setAtivo(u.getAtivo()); r.setCriadoEm(u.getCriadoEm());
        return r;
    }
}

@Service @RequiredArgsConstructor @Slf4j
class ProjetoService {
    private final ProjetoRepository projetoRepo;
    private final TarefaRepository tarefaRepo;
    private final UsuarioRepository usuarioRepo;

    @Transactional
    public ProjetoResponse criar(ProjetoRequest req, Long gestorId) {
        Projeto p = new Projeto();
        p.setNome(req.getNome()); p.setDescricao(req.getDescricao());
        p.setResponsavelId(gestorId); p.setPrazo(req.getPrazo());
        return toResponse(projetoRepo.save(p));
    }

    @Cacheable(value = "projetos", key = "#gestorId")
    public List<ProjetoResponse> listarPorGestor(Long gestorId) {
        return projetoRepo.findByResponsavelId(gestorId).stream().map(this::toResponse).collect(Collectors.toList());
    }

    public List<ProjetoResponse> listarTodos() {
        return projetoRepo.findAll().stream().map(this::toResponse).collect(Collectors.toList());
    }

    private ProjetoResponse toResponse(Projeto p) {
        ProjetoResponse r = new ProjetoResponse();
        r.setId(p.getId()); r.setNome(p.getNome()); r.setDescricao(p.getDescricao());
        r.setResponsavelId(p.getResponsavelId()); r.setStatus(p.getStatus().name());
        r.setPrazo(p.getPrazo()); r.setCriadoEm(p.getCriadoEm());
        r.setTotalTarefas(tarefaRepo.countByProjetoId(p.getId()));
        r.setTarefasConcluidas(tarefaRepo.countByProjetoIdAndStatus(p.getId(), Tarefa.StatusTarefa.CONCLUIDA));
        return r;
    }
}

@Service @RequiredArgsConstructor @Slf4j
class TarefaService {
    private final TarefaRepository tarefaRepo;
    private final UsuarioRepository usuarioRepo;
    private final ProjetoRepository projetoRepo;
    private final HistoricoStatusRepository historicoRepo;
    private final ComentarioRepository comentarioRepo;
    private final NotificacaoProducer notificacaoProducer;

    @Transactional
    @CacheEvict(value = "tarefas", allEntries = true)
    public TarefaResponse criar(TarefaRequest req, Long criadorId) {
        Tarefa t = new Tarefa();
        t.setTitulo(req.getTitulo()); t.setDescricao(req.getDescricao());
        t.setProjetoId(req.getProjetoId()); t.setCriadorId(criadorId);
        t.setPrioridade(Tarefa.Prioridade.valueOf(req.getPrioridade().toUpperCase()));
        t.setTempoEstimadoHoras(req.getTempoEstimadoHoras()); t.setPrazo(req.getPrazo());

        if (req.getEmailResponsavel() != null && !req.getEmailResponsavel().isBlank()) {
            Usuario responsavel = usuarioRepo.findByEmail(req.getEmailResponsavel())
                    .orElseThrow(() -> new RuntimeException("Funcionário não encontrado: " + req.getEmailResponsavel()));
            t.setResponsavelId(responsavel.getId());
        }

        Tarefa salva = tarefaRepo.save(t);
        registrarHistorico(salva.getId(), null, "PENDENTE", criadorId, "Tarefa criada");

        if (salva.getResponsavelId() != null) {
            enviarNotificacaoAtribuicao(salva, criadorId, "NOVA_ATRIBUICAO");
        }

        log.info("Tarefa criada: id={}, titulo={}", salva.getId(), salva.getTitulo());
        return toResponse(salva);
    }

    @Transactional
    @CacheEvict(value = "tarefas", allEntries = true)
    public TarefaResponse atribuir(Long tarefaId, AtribuirRequest req, Long gestorId) {
        Tarefa t = tarefaRepo.findById(tarefaId).orElseThrow(() -> new RuntimeException("Tarefa não encontrada"));
        Usuario responsavel = usuarioRepo.findByEmail(req.getEmailResponsavel())
                .orElseThrow(() -> new RuntimeException("Funcionário não encontrado: " + req.getEmailResponsavel()));

        t.setResponsavelId(responsavel.getId());
        Tarefa salva = tarefaRepo.save(t);
        enviarNotificacaoAtribuicao(salva, gestorId, "ATRIBUICAO");
        log.info("Tarefa {} atribuída para {}", tarefaId, req.getEmailResponsavel());
        return toResponse(salva);
    }

    @Transactional
    @CacheEvict(value = "tarefas", allEntries = true)
    public TarefaResponse atualizarStatus(Long tarefaId, AtualizarStatusRequest req, Long usuarioId) {
        Tarefa t = tarefaRepo.findById(tarefaId).orElseThrow(() -> new RuntimeException("Tarefa não encontrada"));
        String statusAnterior = t.getStatus().name();

        t.setStatus(req.getStatus());
        if (req.getStatus() == Tarefa.StatusTarefa.EM_ANDAMENTO && t.getIniciadaEm() == null)
            t.setIniciadaEm(LocalDateTime.now());
        if (req.getStatus() == Tarefa.StatusTarefa.CONCLUIDA)
            t.setConcluidaEm(LocalDateTime.now());

        Tarefa salva = tarefaRepo.save(t);
        registrarHistorico(tarefaId, statusAnterior, req.getStatus().name(), usuarioId, req.getObservacao());
        log.info("Tarefa {} status: {} → {}", tarefaId, statusAnterior, req.getStatus());
        return toResponse(salva);
    }

    @Cacheable(value = "tarefas", key = "'projeto:' + #projetoId")
    public List<TarefaResponse> listarPorProjeto(Long projetoId) {
        return tarefaRepo.findByProjetoId(projetoId).stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Cacheable(value = "tarefas", key = "'responsavel:' + #responsavelId")
    public List<TarefaResponse> listarPorResponsavel(Long responsavelId) {
        return tarefaRepo.findByResponsavelId(responsavelId).stream().map(this::toResponse).collect(Collectors.toList());
    }

    public List<ComentarioResponse> listarComentarios(Long tarefaId) {
        return comentarioRepo.findByTarefaIdOrderByCriadoEmDesc(tarefaId).stream().map(c -> {
            ComentarioResponse r = new ComentarioResponse();
            r.setId(c.getId()); r.setTarefaId(c.getTarefaId());
            r.setConteudo(c.getConteudo()); r.setCriadoEm(c.getCriadoEm());
            usuarioRepo.findById(c.getAutorId()).ifPresent(u -> r.setNomeAutor(u.getNome()));
            return r;
        }).collect(Collectors.toList());
    }

    @Transactional
    public ComentarioResponse adicionarComentario(Long tarefaId, ComentarioRequest req, Long autorId) {
        Comentario c = new Comentario();
        c.setTarefaId(tarefaId); c.setAutorId(autorId); c.setConteudo(req.getConteudo());
        Comentario salvo = comentarioRepo.save(c);
        ComentarioResponse r = new ComentarioResponse();
        r.setId(salvo.getId()); r.setTarefaId(tarefaId); r.setConteudo(salvo.getConteudo()); r.setCriadoEm(salvo.getCriadoEm());
        usuarioRepo.findById(autorId).ifPresent(u -> r.setNomeAutor(u.getNome()));
        return r;
    }

    public List<HistoricoResponse> listarHistorico(Long tarefaId) {
        return historicoRepo.findByTarefaIdOrderByAlteradoEmDesc(tarefaId).stream().map(h -> {
            HistoricoResponse r = new HistoricoResponse();
            r.setStatusAnterior(h.getStatusAnterior()); r.setStatusNovo(h.getStatusNovo());
            r.setObservacao(h.getObservacao()); r.setAlteradoEm(h.getAlteradoEm());
            usuarioRepo.findById(h.getAlteradoPor()).ifPresent(u -> r.setAlteradoPor(u.getNome()));
            return r;
        }).collect(Collectors.toList());
    }

    private void registrarHistorico(Long tarefaId, String anterior, String novo, Long userId, String obs) {
        HistoricoStatus h = new HistoricoStatus();
        h.setTarefaId(tarefaId); h.setStatusAnterior(anterior);
        h.setStatusNovo(novo); h.setAlteradoPor(userId); h.setObservacao(obs);
        historicoRepo.save(h);
    }

    private void enviarNotificacaoAtribuicao(Tarefa tarefa, Long gestorId, String tipo) {
        try {
            Usuario gestor = usuarioRepo.findById(gestorId).orElseThrow();
            Usuario responsavel = usuarioRepo.findById(tarefa.getResponsavelId()).orElseThrow();
            NotificacaoMessage msg = new NotificacaoMessage();
            msg.setTarefaId(tarefa.getId()); msg.setTitulo(tarefa.getTitulo());
            msg.setEmailResponsavel(responsavel.getEmail()); msg.setNomeResponsavel(responsavel.getNome());
            msg.setEmailGestor(gestor.getEmail()); msg.setNomeGestor(gestor.getNome());
            msg.setTipo(tipo);
            msg.setMensagem(String.format("O gestor %s atribuiu a tarefa '%s' para você.", gestor.getNome(), tarefa.getTitulo()));
            msg.setEnviadoEm(LocalDateTime.now());
            notificacaoProducer.notificarAtribuicao(msg);
        } catch (Exception e) {
            log.error("Falha ao enviar notificação: {}", e.getMessage());
        }
    }

    private TarefaResponse toResponse(Tarefa t) {
        TarefaResponse r = new TarefaResponse();
        r.setId(t.getId()); r.setTitulo(t.getTitulo()); r.setDescricao(t.getDescricao());
        r.setProjetoId(t.getProjetoId()); r.setCriadorId(t.getCriadorId());
        r.setResponsavelId(t.getResponsavelId());
        r.setStatus(t.getStatus().name()); r.setPrioridade(t.getPrioridade().name());
        r.setTempoEstimadoHoras(t.getTempoEstimadoHoras()); r.setPrazo(t.getPrazo());
        r.setIniciadaEm(t.getIniciadaEm()); r.setConcluidaEm(t.getConcluidaEm());
        r.setCriadoEm(t.getCriadoEm()); r.setAtualizadoEm(t.getAtualizadoEm());
        projetoRepo.findById(t.getProjetoId()).ifPresent(p -> r.setNomeProjeto(p.getNome()));
        usuarioRepo.findById(t.getCriadorId()).ifPresent(u -> r.setNomeCriador(u.getNome()));
        if (t.getResponsavelId() != null) {
            usuarioRepo.findById(t.getResponsavelId()).ifPresent(u -> {
                r.setNomeResponsavel(u.getNome()); r.setEmailResponsavel(u.getEmail());
            });
        }
        return r;
    }
}

@Service @RequiredArgsConstructor @Slf4j
class DashboardService {
    private final ProjetoRepository projetoRepo;
    private final TarefaRepository tarefaRepo;
    private final UsuarioRepository usuarioRepo;

    public DashboardGestorResponse dashboardGestor(Long gestorId) {
        DashboardGestorResponse r = new DashboardGestorResponse();
        r.setTotalProjetos((long) projetoRepo.findByResponsavelId(gestorId).size());
        r.setTotalTarefas(tarefaRepo.findByProjetoId(gestorId).stream().count());
        r.setTarefasAtrasadas((long) tarefaRepo.findAllAtrasadas(LocalDateTime.now()).size());
        List<Projeto> projetos = projetoRepo.findByResponsavelId(gestorId);
        long pendentes = 0, emAndamento = 0, concluidas = 0;
        for (Projeto p : projetos) {
            pendentes += tarefaRepo.countByProjetoIdAndStatus(p.getId(), Tarefa.StatusTarefa.PENDENTE);
            emAndamento += tarefaRepo.countByProjetoIdAndStatus(p.getId(), Tarefa.StatusTarefa.EM_ANDAMENTO);
            concluidas += tarefaRepo.countByProjetoIdAndStatus(p.getId(), Tarefa.StatusTarefa.CONCLUIDA);
        }
        r.setTarefasPendentes(pendentes); r.setTarefasEmAndamento(emAndamento); r.setTarefasConcluidas(concluidas);
        return r;
    }

    public DashboardFuncionarioResponse dashboardFuncionario(Long funcionarioId) {
        Usuario u = usuarioRepo.findById(funcionarioId).orElseThrow();
        DashboardFuncionarioResponse r = new DashboardFuncionarioResponse();
        r.setNome(u.getNome());
        r.setMinhasTarefas(tarefaRepo.countByResponsavelId(funcionarioId));
        r.setPendentes(tarefaRepo.countByResponsavelIdAndStatus(funcionarioId, Tarefa.StatusTarefa.PENDENTE));
        r.setEmAndamento(tarefaRepo.countByResponsavelIdAndStatus(funcionarioId, Tarefa.StatusTarefa.EM_ANDAMENTO));
        r.setConcluidas(tarefaRepo.countByResponsavelIdAndStatus(funcionarioId, Tarefa.StatusTarefa.CONCLUIDA));
        return r;
    }
}
