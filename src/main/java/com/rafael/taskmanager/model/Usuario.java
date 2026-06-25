package com.rafael.taskmanager.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.*;

@Entity @Table(name = "usuarios") @Data @NoArgsConstructor
public class Usuario {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false) private String nome;
    @Column(unique = true, nullable = false) private String email;
    @Column(name = "senha_hash", nullable = false) private String senhaHash;
    @Enumerated(EnumType.STRING) private Perfil perfil = Perfil.FUNCIONARIO;
    private Boolean ativo = true;
    @Column(name = "criado_em") private LocalDateTime criadoEm = LocalDateTime.now();
    public enum Perfil { GESTOR, FUNCIONARIO }
}

@Entity @Table(name = "projetos") @Data @NoArgsConstructor
class Projeto {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false) private String nome;
    private String descricao;
    @Column(name = "responsavel_id", nullable = false) private Long responsavelId;
    @Enumerated(EnumType.STRING) private StatusProjeto status = StatusProjeto.ATIVO;
    private LocalDate prazo;
    @Column(name = "criado_em") private LocalDateTime criadoEm = LocalDateTime.now();
    public enum StatusProjeto { ATIVO, PAUSADO, CONCLUIDO, CANCELADO }
}

@Entity @Table(name = "tarefas") @Data @NoArgsConstructor
class Tarefa {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false) private String titulo;
    private String descricao;
    @Column(name = "projeto_id", nullable = false) private Long projetoId;
    @Column(name = "criador_id", nullable = false) private Long criadorId;
    @Column(name = "responsavel_id") private Long responsavelId;
    @Enumerated(EnumType.STRING) private StatusTarefa status = StatusTarefa.PENDENTE;
    @Enumerated(EnumType.STRING) private Prioridade prioridade = Prioridade.MEDIA;
    @Column(name = "tempo_estimado_horas") private BigDecimal tempoEstimadoHoras;
    private LocalDateTime prazo;
    @Column(name = "iniciada_em") private LocalDateTime iniciadaEm;
    @Column(name = "concluida_em") private LocalDateTime concluidaEm;
    @Column(name = "criado_em") private LocalDateTime criadoEm = LocalDateTime.now();
    @Column(name = "atualizado_em") private LocalDateTime atualizadoEm;
    @PreUpdate public void preUpdate() { this.atualizadoEm = LocalDateTime.now(); }
    public enum StatusTarefa { PENDENTE, EM_ANDAMENTO, EM_REVISAO, CONCLUIDA, CANCELADA }
    public enum Prioridade { BAIXA, MEDIA, ALTA, URGENTE }
}

@Entity @Table(name = "comentarios") @Data @NoArgsConstructor
class Comentario {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "tarefa_id", nullable = false) private Long tarefaId;
    @Column(name = "autor_id", nullable = false) private Long autorId;
    @Column(nullable = false) private String conteudo;
    @Column(name = "criado_em") private LocalDateTime criadoEm = LocalDateTime.now();
}

@Entity @Table(name = "historico_status") @Data @NoArgsConstructor
class HistoricoStatus {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "tarefa_id", nullable = false) private Long tarefaId;
    @Column(name = "status_anterior") private String statusAnterior;
    @Column(name = "status_novo", nullable = false) private String statusNovo;
    @Column(name = "alterado_por", nullable = false) private Long alteradoPor;
    private String observacao;
    @Column(name = "alterado_em") private LocalDateTime alteradoEm = LocalDateTime.now();
}
