package com.ifsp.forum.business;

import com.ifsp.forum.client.UsuarioClient;
import com.ifsp.forum.dto.PostRequestDTO;
import com.ifsp.forum.dto.PostResponseDTO;
import com.ifsp.forum.entidys.Post;
import com.ifsp.forum.entidys.Topico;
import com.ifsp.forum.repository.PostRepository;
import com.ifsp.forum.repository.TopicoRepository;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PostService {

    private final PostRepository postRepository;
    private final TopicoRepository topicoRepository;
    private final UsuarioClient usuarioClient;

    public void salvarPost(PostRequestDTO dto) {
        Topico topico = topicoRepository.findById(dto.getTopicoId())
                .orElseThrow(() -> new RuntimeException("Tópico não encontrado"));

        // Busca os dados do usuário no Monolito via Rede
        try {
            usuarioClient.buscarUsuario(dto.getUsuarioId());
        } catch (FeignException.NotFound e) {
            throw new RuntimeException("Usuário não encontrado no sistema principal.");
        } catch (Exception e) {
            throw new RuntimeException("Erro de comunicação ao validar usuário.");
        }

        Post post = Post.builder()
                .conteudo(dto.getConteudo())
                .descricao(dto.getDescricao())
                .topico(topico)
                .usuarioId(dto.getUsuarioId())
                .build();

        postRepository.saveAndFlush(post);
    }

    public PostResponseDTO buscarPostPorId(Long id) {
        Post post = postRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Post não encontrado"));
        return toResponse(post);
    }

    public List<PostResponseDTO> listarPosts() {
        return postRepository.findAll()
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public void atualizarPost(Long id, PostRequestDTO dto) {
        Post postExistente = postRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Post não encontrado"));

        if (dto.getDescricao() != null) postExistente.setDescricao(dto.getDescricao());
        if (dto.getConteudo() != null) postExistente.setConteudo(dto.getConteudo());

        postRepository.saveAndFlush(postExistente);
    }

    public void deletarPostPorId(Long id) {
        if (!postRepository.existsById(id)) {
            throw new RuntimeException("Post com ID " + id + " não encontrado.");
        }
        postRepository.deleteById(id);
    }

    public List<PostResponseDTO> buscarPostsPorTopico(Long topicoId) {
        return postRepository.findByTopicoId(topicoId)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public List<PostResponseDTO> buscarPostsPorUsuario(Long usuarioId) {
        return postRepository.findByUsuarioId(usuarioId)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private PostResponseDTO toResponse(Post post) {
        return PostResponseDTO.builder()
                .id(post.getId())
                .conteudo(post.getConteudo())
                .descricao(post.getDescricao())
                .topicoId(post.getTopico() != null ? post.getTopico().getId() : null)
                .usuarioId(post.getUsuarioId())
                .build();
    }
}
