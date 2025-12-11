package com.ifsp.forum.business;

import com.ifsp.forum.client.UsuarioClient;
import com.ifsp.forum.dto.ForumRequestDTO;
import com.ifsp.forum.dto.ForumResponseDTO;
import com.ifsp.forum.dto.UsuarioIntegrationDTO;
import com.ifsp.forum.entidys.Forum;
import com.ifsp.forum.repository.ForumRepository;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ForumService {

    private final ForumRepository forumRepository;
    private final UsuarioClient usuarioClient;

    public void salvarForum(ForumRequestDTO forumRequestDTO) {
        Long usuarioId = forumRequestDTO.getUsuarioId();

        if (usuarioId == null) {
            throw new RuntimeException("ID do usuário é obrigatório para criar um fórum");
        }

        // Busca os dados do usuário no Monolito via Rede
        UsuarioIntegrationDTO usuarioDTO;
        try {
            usuarioDTO = usuarioClient.buscarUsuario(usuarioId);
        } catch (FeignException.NotFound e) {
            throw new RuntimeException("Usuário não encontrado.");
        } catch (Exception e) {
            throw new RuntimeException("Erro ao comunicar com serviço de usuários.");
        }

        String tipo = usuarioDTO.getTipo();
        boolean podeCriar = "PROFESSOR".equalsIgnoreCase(tipo) || "ADMIN".equalsIgnoreCase(tipo);

        if (!podeCriar) {
            throw new RuntimeException("Usuário sem permissão para criar Fóruns.");
        }

        Forum forum = Forum.builder()
                .nome(forumRequestDTO.getNome())
                .descricao(forumRequestDTO.getDescricao())
                .usuariosIds(List.of(usuarioId))
                .build();

        forumRepository.saveAndFlush(forum);
    }

    public List<ForumResponseDTO> listarForuns() {
        return forumRepository.findAll().stream()
                .map(this::toResponseDTO)
                .collect(Collectors.toList());
    }

    public ForumResponseDTO buscarForumPorId(Long id) {
        Forum forum = forumRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Fórum não encontrado"));

        return toResponseDTO(forum);
    }

    public void atualizarForum(Long id, ForumRequestDTO forumRequestDTO) {
        Forum forumExistente = forumRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Fórum não encontrado"));

        if (forumRequestDTO.getNome() != null) {
            forumExistente.setNome(forumRequestDTO.getNome());
        }
        if (forumRequestDTO.getDescricao() != null) {
            forumExistente.setDescricao(forumRequestDTO.getDescricao());
        }

        forumRepository.saveAndFlush(forumExistente);
    }

    public void deletarForum(Long id) {
        if (!forumRepository.existsById(id)) {
            throw new RuntimeException("Fórum não encontrado");
        }
        forumRepository.deleteById(id);
    }

    private ForumResponseDTO toResponseDTO(Forum forum) {
        return ForumResponseDTO.builder()
                .id(forum.getId())
                .nome(forum.getNome())
                .descricao(forum.getDescricao())
                .topicosIds(forum.getTopicos() != null
                        ? forum.getTopicos().stream().map(t -> t.getId()).collect(Collectors.toList())
                        : null)
                .build();
    }
}