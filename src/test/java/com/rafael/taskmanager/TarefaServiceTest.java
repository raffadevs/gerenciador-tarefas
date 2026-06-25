package com.rafael.taskmanager;

import com.rafael.taskmanager.dto.TaskDTO.*;
import com.rafael.taskmanager.messaging.NotificacaoProducer;
import com.rafael.taskmanager.model.*;
import com.rafael.taskmanager.repository.*;
import com.rafael.taskmanager.service.TarefaService;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TarefaServiceTest {

    @Mock private TarefaRepository tarefaRepo;
    @Mock private UsuarioRepository usuarioRepo;
    @Mock private ProjetoRepository projetoRepo;
    @Mock private HistoricoStatusRepository historicoRepo;
    @Mock private ComentarioRepository comentarioRepo;
    @Mock private NotificacaoProducer notificacaoProducer;

    @InjectMocks private TarefaService tarefaService;

    @Test
    @DisplayName("Deve criar tarefa e notificar via RabbitMQ ao atribuir por email")
    void deveCriarTarefaENotificar() {
        TarefaRequest req = new TarefaRequest();
        req.setTitulo("Implementar login"); req.setProjetoId(1L);
        req.setEmailResponsavel("dev@empresa.com");

        Usuario responsavel = new Usuario();
        responsavel.setId(2L); responsavel.setNome("Dev Silva");
        responsavel.setEmail("dev@empresa.com");

        Usuario gestor = new Usuario();
        gestor.setId(1L); gestor.setNome("Gestor João");
        gestor.setEmail("gestor@empresa.com");

        Tarefa tarefaSalva = new Tarefa();
        tarefaSalva.setId(1L); tarefaSalva.setTitulo("Implementar login");
        tarefaSalva.setProjetoId(1L); tarefaSalva.setCriadorId(1L);
        tarefaSalva.setResponsavelId(2L);

        when(usuarioRepo.findByEmail("dev@empresa.com")).thenReturn(Optional.of(responsavel));
        when(tarefaRepo.save(any())).thenReturn(tarefaSalva);
        when(historicoRepo.save(any())).thenReturn(new HistoricoStatus());
        when(usuarioRepo.findById(1L)).thenReturn(Optional.of(gestor));
        when(usuarioRepo.findById(2L)).thenReturn(Optional.of(responsavel));
        when(projetoRepo.findById(1L)).thenReturn(Optional.empty());

        TarefaResponse response = tarefaService.criar(req, 1L);

        assertNotNull(response);
        assertEquals("Implementar login", response.getTitulo());
        verify(notificacaoProducer, times(1)).notificarAtribuicao(any());
    }

    @Test
    @DisplayName("Deve atualizar status e registrar no histórico")
    void deveAtualizarStatusERegistrarHistorico() {
        Tarefa tarefa = new Tarefa();
        tarefa.setId(1L); tarefa.setStatus(Tarefa.StatusTarefa.PENDENTE);
        tarefa.setCriadorId(1L); tarefa.setProjetoId(1L);

        when(tarefaRepo.findById(1L)).thenReturn(Optional.of(tarefa));
        when(tarefaRepo.save(any())).thenReturn(tarefa);
        when(historicoRepo.save(any())).thenReturn(new HistoricoStatus());
        when(projetoRepo.findById(any())).thenReturn(Optional.empty());
        when(usuarioRepo.findById(any())).thenReturn(Optional.empty());

        AtualizarStatusRequest req = new AtualizarStatusRequest();
        req.setStatus(Tarefa.StatusTarefa.EM_ANDAMENTO);
        req.setObservacao("Iniciando desenvolvimento");

        TarefaResponse response = tarefaService.atualizarStatus(1L, req, 1L);

        assertNotNull(response);
        verify(historicoRepo, times(1)).save(any());
    }

    @Test
    @DisplayName("Deve lançar exceção ao atribuir para email inexistente")
    void deveLancarExcecaoEmailInexistente() {
        Tarefa tarefa = new Tarefa();
        tarefa.setId(1L);

        when(tarefaRepo.findById(1L)).thenReturn(Optional.of(tarefa));
        when(usuarioRepo.findByEmail("naoexiste@email.com")).thenReturn(Optional.empty());

        AtribuirRequest req = new AtribuirRequest();
        req.setEmailResponsavel("naoexiste@email.com");

        assertThrows(RuntimeException.class, () -> tarefaService.atribuir(1L, req, 1L));
        verify(notificacaoProducer, never()).notificarAtribuicao(any());
    }
}
