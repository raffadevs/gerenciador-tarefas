package com.rafael.taskmanager.repository;

import com.rafael.taskmanager.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.*;

@Repository public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByEmail(String email);
    boolean existsByEmail(String email);
}

@Repository interface ProjetoRepository extends JpaRepository<Projeto, Long> {
    List<Projeto> findByResponsavelId(Long responsavelId);
    List<Projeto> findByStatus(Projeto.StatusProjeto status);
}

@Repository interface TarefaRepository extends JpaRepository<Tarefa, Long> {
    List<Tarefa> findByProjetoId(Long projetoId);
    List<Tarefa> findByResponsavelId(Long responsavelId);
    List<Tarefa> findByResponsavelIdAndStatus(Long responsavelId, Tarefa.StatusTarefa status);
    List<Tarefa> findByProjetoIdAndStatus(Long projetoId, Tarefa.StatusTarefa status);
    Long countByProjetoId(Long projetoId);
    Long countByProjetoIdAndStatus(Long projetoId, Tarefa.StatusTarefa status);
    Long countByResponsavelId(Long responsavelId);
    Long countByResponsavelIdAndStatus(Long responsavelId, Tarefa.StatusTarefa status);

    @Query("SELECT t FROM Tarefa t WHERE t.responsavelId = :id AND t.prazo < :agora AND t.status NOT IN ('CONCLUIDA','CANCELADA')")
    List<Tarefa> findAtrasadasByResponsavel(Long id, LocalDateTime agora);

    @Query("SELECT t FROM Tarefa t WHERE t.prazo < :agora AND t.status NOT IN ('CONCLUIDA','CANCELADA')")
    List<Tarefa> findAllAtrasadas(LocalDateTime agora);
}

@Repository interface ComentarioRepository extends JpaRepository<Comentario, Long> {
    List<Comentario> findByTarefaIdOrderByCriadoEmDesc(Long tarefaId);
}

@Repository interface HistoricoStatusRepository extends JpaRepository<HistoricoStatus, Long> {
    List<HistoricoStatus> findByTarefaIdOrderByAlteradoEmDesc(Long tarefaId);
}
