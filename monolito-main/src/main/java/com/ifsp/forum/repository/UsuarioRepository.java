package com.ifsp.forum.repository;

import com.ifsp.forum.entidys.Usuario;
import com.ifsp.forum.entidys.TipoUsuario;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmail(String email);
    Optional<Usuario> findByNome(String nome);

    @Transactional
    void deleteByEmail(String email);

    List<Usuario> findByTipo(TipoUsuario tipo);
}
