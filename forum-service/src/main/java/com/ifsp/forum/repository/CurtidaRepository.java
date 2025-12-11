package com.ifsp.forum.repository;

import com.ifsp.forum.entidys.Curtida; // Confirme se a pasta é 'entidys' ou 'entity'
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CurtidaRepository extends JpaRepository<Curtida, Long> {

    boolean existsByUsuarioIdAndPostId(Long usuarioId, Long postId);

    // Verifica se já existe uma curtida deste usuário neste comentário
    boolean existsByUsuarioIdAndComentarioId(Long usuarioId, Long comentarioId);
}