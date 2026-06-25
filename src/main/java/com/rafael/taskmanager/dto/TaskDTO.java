package com.rafael.taskmanager.dto;

import com.rafael.taskmanager.model.Tarefa;
import jakarta.validation.constraints.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;

public class TaskDTO {

    @Data public static class LoginRequest {
        @NotBlank private String email;
        @NotBlank private String senha;
    }

    @Data public static class LoginResponse {
        private String token; private String nome; private String email; private String perfil;
        public LoginResponse(String t, String n, String e, String p) { token=t; nome=n; email=e; perfil=p; }
    }

    @Data public static class UsuarioRequest {
        @NotBlank private String nome;
        @NotBlank @Email private String email;
        @NotBlank @Size(min=6) private String senha;
        private String perfil = "FUNCIONARIO";
    }

    @Data public static class UsuarioResponse {
        private Long id; private String nome; private String email;
        private String perfil; private Boolean ativo; private LocalDateTime criadoEm;
    }

    @Data public static class ProjetoRequest {
        @NotBlank private String nome;
        private String descricao;
        private LocalDate prazo;
    }

    @Data public static class ProjetoResponse {
        private Long id; private String nome; private String descricao;
        private Long responsavelId; private String status;
        private LocalDate prazo; private LocalDateTime criadoEm;
        private Long totalTarefas; private Long tarefasConcluidas;
    }

    @Data public static class TarefaRequest {
        @NotBlank(message = "Título obrigatório") private String titulo;
        private String descricao;
        @NotNull(message = "Projeto obrigatório") private Long projetoId;
        private String emailResponsavel;
        private String prioridade = "MEDIA";
        private BigDecimal tempoEstimadoHoras;
        private LocalDateTime prazo;
    }

    @Data public static class TarefaResponse {
        private Long id; private String titulo; private String descricao;
        private Long projetoId; private String nomeProjeto;
        private Long criadorId; private String nomeCriador;
        private Long responsavelId; private String nomeResponsavel; private String emailResponsavel;
        private String status; private String prioridade;
        private BigDecimal tempoEstimadoHoras; private LocalDateTime prazo;
        private LocalDateTime iniciadaEm; private LocalDateTime concluidaEm;
        private LocalDateTime criadoEm; private LocalDateTime atualizadoEm;
    }

    @Data public static class AtualizarStatusRequest {
        @NotNull private Tarefa.StatusTarefa status;
        private String observacao;
    }

    @Data public static class AtribuirRequest {
        @NotBlank @Email private String emailResponsavel;
    }

    @Data public static class ComentarioRequest {
        @NotBlank private String conteudo;
    }

    @Data public static class ComentarioResponse {
        private Long id; private Long tarefaId; private String nomeAutor;
        private String conteudo; private LocalDateTime criadoEm;
    }

    @Data public static class HistoricoResponse {
        private String statusAnterior; private String statusNovo;
        private String alteradoPor; private String observacao; private LocalDateTime alteradoEm;
    }

    @Data public static class DashboardGestorResponse {
        private Long totalProjetos; private Long totalTarefas;
        private Long tarefasPendentes; private Long tarefasEmAndamento;
        private Long tarefasConcluidas; private Long tarefasAtrasadas;
        private List<ProjetoResponse> projetos;
    }

    @Data public static class DashboardFuncionarioResponse {
        private String nome; private Long minhasTarefas;
        private Long pendentes; private Long emAndamento; private Long concluidas;
        private List<TarefaResponse> tarefasRecentes;
    }

    @Data public static class NotificacaoMessage {
        private Long tarefaId; private String titulo;
        private String emailResponsavel; private String nomeResponsavel;
        private String emailGestor; private String nomeGestor;
        private String tipo; private String mensagem;
        private LocalDateTime enviadoEm;
    }
}
