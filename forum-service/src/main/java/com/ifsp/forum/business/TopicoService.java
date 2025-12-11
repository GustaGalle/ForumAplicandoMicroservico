package com.ifsp.forum.business;

import com.ifsp.forum.client.UsuarioClient;
import com.ifsp.forum.dto.TopicoRequestDTO;
import com.ifsp.forum.dto.TopicoResponseDTO;
import com.ifsp.forum.dto.UsuarioIntegrationDTO;
import com.ifsp.forum.entidys.Forum;
import com.ifsp.forum.entidys.Topico;
import com.ifsp.forum.repository.ForumRepository;
import com.ifsp.forum.repository.TopicoRepository;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TopicoService {

    private final TopicoRepository topicoRepository;
    private final ForumRepository forumRepository;
    private final UsuarioClient usuarioClient;

    public void salvarTopico(TopicoRequestDTO dto) {
        if (dto.getUsuarioId() == null) {
            throw new RuntimeException("ID do usuário é obrigatório para criar um tópico");
        }

        // Busca os dados do usuário no Monolito via Rede
        UsuarioIntegrationDTO usuarioDTO;
        try {
            usuarioDTO = usuarioClient.buscarUsuario(dto.getUsuarioId());
        } catch (FeignException.NotFound e) {
            throw new RuntimeException("Usuário não encontrado no sistema principal.");
        } catch (Exception e) {
            throw new RuntimeException("Erro ao validar permissões do usuário.");
        }

        String tipoUsuario = usuarioDTO.getTipo();

        boolean isAutorizado = "PROFESSOR".equalsIgnoreCase(tipoUsuario) ||
                "ALUNO_VETERANO".equalsIgnoreCase(tipoUsuario);

        if (!isAutorizado) {
            throw new RuntimeException("Apenas professores ou alunos veteranos podem criar tópicos.");
        }

        Forum forum = forumRepository.findById(dto.getForumId())
                .orElseThrow(() -> new RuntimeException("Fórum não encontrado"));

        Topico topico = Topico.builder()
                .titulo(dto.getTitulo())
                .descricao(dto.getDescricao())
                .forum(forum)
                .build();

        topicoRepository.saveAndFlush(topico);
    }

    public List<TopicoResponseDTO> listarTopicos() {
        return topicoRepository.findAll().stream().map(this::converterParaResponse)
                .collect(Collectors.toList());
    }

    public TopicoResponseDTO buscarTopicoPorId(Long id) {
        Topico topico = topicoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Tópico não encontrado"));
        return converterParaResponse(topico);
    }

    public void atualizarTopico(Long id, TopicoRequestDTO dto) {
        Topico topicoExistente = topicoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Tópico não encontrado"));

        if (dto.getTitulo() != null) topicoExistente.setTitulo(dto.getTitulo());
        if (dto.getDescricao() != null) topicoExistente.setDescricao(dto.getDescricao());
        if (dto.getForumId() != null) {
            Forum forum = forumRepository.findById(dto.getForumId())
                    .orElseThrow(() -> new RuntimeException("Fórum não encontrado"));
            topicoExistente.setForum(forum);
        }

        topicoRepository.saveAndFlush(topicoExistente);
    }

    public void deletarTopicoPorId(Long id) {
        if (!topicoRepository.existsById(id)) {
            throw new RuntimeException("Tópico não encontrado");
        }
        topicoRepository.deleteById(id);
    }

    public List<TopicoResponseDTO> buscarTopicosPorForum(Long forumId) {
        if (!forumRepository.existsById(forumId)) {
            throw new RuntimeException("Fórum não encontrado");
        }

        return topicoRepository.findByForumId(forumId)
                .stream()
                .map(this::converterParaResponse)
                .collect(Collectors.toList());
    }

    private TopicoResponseDTO converterParaResponse(Topico topico) {
        return TopicoResponseDTO.builder()
                .id(topico.getId())
                .titulo(topico.getTitulo())
                .descricao(topico.getDescricao())
                .forumId(topico.getForum() != null ? topico.getForum().getId() : null)
                .postsIds(topico.getPosts() != null
                        ? topico.getPosts().stream().map(p -> p.getId()).collect(Collectors.toList())
                        : null)
                .build();
    }
}