package com.ifsp.forum.business;

import com.ifsp.forum.client.UsuarioClient;
import com.ifsp.forum.dto.ComentarioRequestDTO;
import com.ifsp.forum.dto.ComentarioResponseDTO;
import com.ifsp.forum.entidys.Comentario;
import com.ifsp.forum.entidys.Post;
import com.ifsp.forum.repository.ComentarioRepository;
import com.ifsp.forum.repository.PostRepository;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ComentarioService {

    private final ComentarioRepository comentarioRepository;
    private final PostRepository postRepository;
    private final UsuarioClient usuarioClient;

    public void salvarComentario(ComentarioRequestDTO dto) {
        Post post = postRepository.findById(dto.getPostId())
                .orElseThrow(() -> new RuntimeException("Post não encontrado"));

        // Busca os dados do usuário no Monolito via Rede
        try {
            usuarioClient.buscarUsuario(dto.getUsuarioId());
        } catch (FeignException.NotFound e) {
            throw new RuntimeException("Usuário não encontrado.");
        } catch (Exception e) {
            throw new RuntimeException("Erro ao validar usuário.");
        }

        Comentario comentario = Comentario.builder()
                .mensagem(dto.getMensagem())
                .post(post)
                .usuarioId(dto.getUsuarioId())
                .build();

        comentarioRepository.saveAndFlush(comentario);
    }

    public List<ComentarioResponseDTO> listarComentariosPorPost(Long postId) {
        if (!postRepository.existsById(postId)) {
            throw new RuntimeException("Post não encontrado");
        }

        return comentarioRepository.findByPostId(postId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public void deletarComentario(Long id) {
        if (!comentarioRepository.existsById(id)) {
            throw new RuntimeException("Comentário não encontrado");
        }
        comentarioRepository.deleteById(id);
    }

    public void atualizarComentario(Long id, ComentarioRequestDTO dto) {
        Comentario comentario = comentarioRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Comentário não encontrado"));

        if (dto.getMensagem() != null) {
            comentario.setMensagem(dto.getMensagem());
        }

        comentarioRepository.saveAndFlush(comentario);
    }

    private ComentarioResponseDTO toResponse(Comentario comentario) {
        return ComentarioResponseDTO.builder()
                .id(comentario.getId())
                .mensagem(comentario.getMensagem())
                .postId(comentario.getPost().getId())
                .usuarioId(comentario.getUsuarioId())
                .build();
    }
}