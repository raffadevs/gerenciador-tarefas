package com.rafael.taskmanager.controller;

import com.rafael.taskmanager.dto.TaskDTO.*;
import com.rafael.taskmanager.repository.UsuarioRepository;
import com.rafael.taskmanager.service.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api/auth") @RequiredArgsConstructor @Tag(name = "Autenticação")
class AuthController {
    private final AuthService authService;
    @PostMapping("/login") @Operation(summary = "Login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest req) {
        return ResponseEntity.ok(authService.login(req));
    }
}

@RestController @RequestMapping("/api/usuarios") @RequiredArgsConstructor
@Tag(name = "Usuários") @SecurityRequirement(name = "bearerAuth")
class UsuarioController {
    private final AuthService authService;
    @PostMapping @Operation(summary = "Criar usuário (gestor ou funcionário)")
    public ResponseEntity<UsuarioResponse> criar(@Valid @RequestBody UsuarioRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.criarUsuario(req));
    }
    @GetMapping @Operation(summary = "Listar todos os usuários")
    public ResponseEntity<List<UsuarioResponse>> listar() { return ResponseEntity.ok(authService.listarUsuarios()); }
}

@RestController @RequestMapping("/api/projetos") @RequiredArgsConstructor
@Tag(name = "Projetos", description = "Gestão de projetos") @SecurityRequirement(name = "bearerAuth")
class ProjetoController {
    private final ProjetoService projetoService;
    private final UsuarioRepository usuarioRepo;

    @PostMapping @Operation(summary = "Criar projeto")
    public ResponseEntity<ProjetoResponse> criar(@Valid @RequestBody ProjetoRequest req,
            @AuthenticationPrincipal UserDetails ud) {
        Long gestorId = usuarioRepo.findByEmail(ud.getUsername()).orElseThrow().getId();
        return ResponseEntity.status(HttpStatus.CREATED).body(projetoService.criar(req, gestorId));
    }

    @GetMapping @Operation(summary = "Listar todos os projetos")
    public ResponseEntity<List<ProjetoResponse>> listar() { return ResponseEntity.ok(projetoService.listarTodos()); }

    @GetMapping("/meus") @Operation(summary = "Meus projetos (gestor)")
    public ResponseEntity<List<ProjetoResponse>> meusProjetos(@AuthenticationPrincipal UserDetails ud) {
        Long gestorId = usuarioRepo.findByEmail(ud.getUsername()).orElseThrow().getId();
        return ResponseEntity.ok(projetoService.listarPorGestor(gestorId));
    }
}

@RestController @RequestMapping("/api/tarefas") @RequiredArgsConstructor
@Tag(name = "Tarefas", description = "Criação, atribuição e acompanhamento de tarefas")
@SecurityRequirement(name = "bearerAuth")
class TarefaController {
    private final TarefaService tarefaService;
    private final UsuarioRepository usuarioRepo;

    private Long getUserId(UserDetails ud) {
        return usuarioRepo.findByEmail(ud.getUsername()).orElseThrow().getId();
    }

    @PostMapping @Operation(summary = "Criar tarefa com atribuição por email")
    public ResponseEntity<TarefaResponse> criar(@Valid @RequestBody TarefaRequest req,
            @AuthenticationPrincipal UserDetails ud) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tarefaService.criar(req, getUserId(ud)));
    }

    @PatchMapping("/{id}/atribuir")
    @Operation(summary = "Atribuir tarefa a funcionário pelo email",
               description = "Gestor atribui tarefa a um funcionário pelo email. Notificação enviada via RabbitMQ.")
    public ResponseEntity<TarefaResponse> atribuir(@PathVariable Long id,
            @Valid @RequestBody AtribuirRequest req, @AuthenticationPrincipal UserDetails ud) {
        return ResponseEntity.ok(tarefaService.atribuir(id, req, getUserId(ud)));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Atualizar status da tarefa",
               description = "Atualiza o status: PENDENTE → EM_ANDAMENTO → EM_REVISAO → CONCLUIDA. Histórico registrado automaticamente.")
    public ResponseEntity<TarefaResponse> atualizarStatus(@PathVariable Long id,
            @Valid @RequestBody AtualizarStatusRequest req, @AuthenticationPrincipal UserDetails ud) {
        return ResponseEntity.ok(tarefaService.atualizarStatus(id, req, getUserId(ud)));
    }

    @GetMapping("/projeto/{projetoId}")
    @Operation(summary = "Tarefas por projeto (com cache Redis)")
    public ResponseEntity<List<TarefaResponse>> porProjeto(@PathVariable Long projetoId) {
        return ResponseEntity.ok(tarefaService.listarPorProjeto(projetoId));
    }

    @GetMapping("/minhas")
    @Operation(summary = "Minhas tarefas (funcionário logado)")
    public ResponseEntity<List<TarefaResponse>> minhasTarefas(@AuthenticationPrincipal UserDetails ud) {
        return ResponseEntity.ok(tarefaService.listarPorResponsavel(getUserId(ud)));
    }

    @GetMapping("/{id}/comentarios")
    @Operation(summary = "Listar comentários da tarefa")
    public ResponseEntity<List<ComentarioResponse>> comentarios(@PathVariable Long id) {
        return ResponseEntity.ok(tarefaService.listarComentarios(id));
    }

    @PostMapping("/{id}/comentarios")
    @Operation(summary = "Adicionar comentário na tarefa")
    public ResponseEntity<ComentarioResponse> comentar(@PathVariable Long id,
            @Valid @RequestBody ComentarioRequest req, @AuthenticationPrincipal UserDetails ud) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tarefaService.adicionarComentario(id, req, getUserId(ud)));
    }

    @GetMapping("/{id}/historico")
    @Operation(summary = "Histórico de status da tarefa")
    public ResponseEntity<List<HistoricoResponse>> historico(@PathVariable Long id) {
        return ResponseEntity.ok(tarefaService.listarHistorico(id));
    }
}

@RestController @RequestMapping("/api/dashboard") @RequiredArgsConstructor
@Tag(name = "Dashboard") @SecurityRequirement(name = "bearerAuth")
class DashboardController {
    private final DashboardService dashboardService;
    private final UsuarioRepository usuarioRepo;

    @GetMapping("/gestor")
    @Operation(summary = "Dashboard do gestor com métricas de projetos e tarefas")
    public ResponseEntity<DashboardGestorResponse> dashboardGestor(@AuthenticationPrincipal UserDetails ud) {
        Long id = usuarioRepo.findByEmail(ud.getUsername()).orElseThrow().getId();
        return ResponseEntity.ok(dashboardService.dashboardGestor(id));
    }

    @GetMapping("/funcionario")
    @Operation(summary = "Dashboard do funcionário com suas tarefas")
    public ResponseEntity<DashboardFuncionarioResponse> dashboardFuncionario(@AuthenticationPrincipal UserDetails ud) {
        Long id = usuarioRepo.findByEmail(ud.getUsername()).orElseThrow().getId();
        return ResponseEntity.ok(dashboardService.dashboardFuncionario(id));
    }
}
