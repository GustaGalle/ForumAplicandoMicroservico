package com.ifsp.forum.business;

import com.ifsp.forum.client.UsuarioClient;
import com.ifsp.forum.dto.CurtidaRequestDTO;
import com.ifsp.forum.entidys.Comentario;
import com.ifsp.forum.entidys.Curtida;
import com.ifsp.forum.entidys.Post;
import com.ifsp.forum.repository.ComentarioRepository;
import com.ifsp.forum.repository.CurtidaRepository;
import com.ifsp.forum.repository.PostRepository;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CurtidaService {

    private final CurtidaRepository curtidaRepository;
    private final PostRepository postRepository;
    private final ComentarioRepository comentarioRepository;
    private final UsuarioClient usuarioClient;

    public void curtir(CurtidaRequestDTO dto) {
        // Busca os dados do usuário no Monolito via Rede
        try {
            usuarioClient.buscarUsuario(dto.getUsuarioId());
        } catch (FeignException.NotFound e) {
            throw new RuntimeException("Usuário não encontrado.");
        } catch (Exception e) {
            throw new RuntimeException("Erro ao validar usuário.");
        }

        if (dto.getPostId() != null) {
            Post post = postRepository.findById(dto.getPostId())
                    .orElseThrow(() -> new RuntimeException("Post não encontrado"));

            boolean jaCurtiu = curtidaRepository.existsByUsuarioIdAndPostId(dto.getUsuarioId(), dto.getPostId());

            if (jaCurtiu) {
                throw new RuntimeException("Usuário já curtiu este post");
            }

            Curtida curtida = Curtida.builder()
                    .usuarioId(dto.getUsuarioId())
                    .post(post)
                    .build();

            curtidaRepository.save(curtida);
        }

        else if (dto.getComentarioId() != null) {
            Comentario comentario = comentarioRepository.findById(dto.getComentarioId())
                    .orElseThrow(() -> new RuntimeException("Comentário não encontrado"));

            boolean jaCurtiu = curtidaRepository.existsByUsuarioIdAndComentarioId(dto.getUsuarioId(), dto.getComentarioId());

            if (jaCurtiu) {
                throw new RuntimeException("Usuário já curtiu este comentário");
            }

            Curtida curtida = Curtida.builder()
                    .usuarioId(dto.getUsuarioId())
                    .comentario(comentario)
                    .build();

            curtidaRepository.save(curtida);
        } else {
            throw new RuntimeException("É necessário informar um Post ou Comentário para curtir.");
        }
    }

    public void removerCurtida(Long id) {
        if (!curtidaRepository.existsById(id)) {
            throw new RuntimeException("Curtida não encontrada");
        }
        curtidaRepository.deleteById(id);
    }
}