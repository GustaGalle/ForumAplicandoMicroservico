package com.ifsp.forum.repository;

import com.ifsp.forum.entidys.Submissao;
import com.ifsp.forum.entidys.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SubmissaoRepository extends JpaRepository<Submissao, Long> {

    // Busca por objeto Usuário
    List<Submissao> findByUsuario(Usuario usuario);

    // Busca por ID do Usuário
    List<Submissao> findByUsuarioId(Long usuarioId);

    List<Submissao> findByAlgoritmoId(Long algoritmoId);
}