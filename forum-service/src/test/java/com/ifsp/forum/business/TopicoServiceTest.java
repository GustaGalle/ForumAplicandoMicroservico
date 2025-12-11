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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Testes do TopicoService - Regras de Negócio")
class TopicoServiceTest {

    @Mock
    private TopicoRepository topicoRepository;

    @Mock
    private ForumRepository forumRepository;

    @Mock
    private UsuarioClient usuarioClient;

    @InjectMocks
    private TopicoService topicoService;

    private TopicoRequestDTO topicoRequestDTO;
    private UsuarioIntegrationDTO usuarioDTO;
    private Forum forum;

    @BeforeEach
    void setUp() {
        topicoRequestDTO = new TopicoRequestDTO();
        topicoRequestDTO.setTitulo("Threads em Java");
        topicoRequestDTO.setDescricao("Como usar threads");
        topicoRequestDTO.setForumId(1L);
        topicoRequestDTO.setUsuarioId(1L);

        usuarioDTO = new UsuarioIntegrationDTO();
        usuarioDTO.setId(1L);
        usuarioDTO.setNome("Professor Teste");
        usuarioDTO.setEmail("professor@teste.com");

        forum = Forum.builder()
                .id(1L)
                .nome("Java Básico")
                .descricao("Discussões sobre Java")
                .build();
    }

    @Test
    @DisplayName("Deve lançar exceção quando usuarioId for nulo")
    void deveLancarExcecaoQuandoUsuarioIdForNulo() {
        topicoRequestDTO.setUsuarioId(null);

        // Act & Assert
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            topicoService.salvarTopico(topicoRequestDTO);
        });

        assertEquals("ID do usuário é obrigatório para criar um tópico", exception.getMessage());
        verify(usuarioClient, never()).buscarUsuario(any());
        verify(forumRepository, never()).findById(any());
        verify(topicoRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Deve lançar exceção quando usuário não for encontrado")
    void deveLancarExcecaoQuandoUsuarioNaoForEncontrado() {
        when(usuarioClient.buscarUsuario(1L))
                .thenThrow(FeignException.NotFound.class);

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            topicoService.salvarTopico(topicoRequestDTO);
        });

        assertEquals("Usuário não encontrado no sistema principal.", exception.getMessage());
        verify(usuarioClient).buscarUsuario(1L);
        verify(forumRepository, never()).findById(any());
        verify(topicoRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Deve lançar exceção quando usuário ALUNO tentar criar tópico")
    void deveLancarExcecaoQuandoAlunoTentarCriarTopico() {
        usuarioDTO.setTipo("ALUNO");
        when(usuarioClient.buscarUsuario(1L)).thenReturn(usuarioDTO);

        // Act & Assert
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            topicoService.salvarTopico(topicoRequestDTO);
        });

        assertEquals("Apenas professores ou alunos veteranos podem criar tópicos.", exception.getMessage());
        verify(usuarioClient).buscarUsuario(1L);
        verify(forumRepository, never()).findById(any());
        verify(topicoRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Deve criar tópico quando usuário for PROFESSOR")
    void deveCriarTopicoQuandoUsuarioForProfessor() {
        usuarioDTO.setTipo("PROFESSOR");
        when(usuarioClient.buscarUsuario(1L)).thenReturn(usuarioDTO);
        when(forumRepository.findById(1L)).thenReturn(Optional.of(forum));
        when(topicoRepository.saveAndFlush(any(Topico.class))).thenAnswer(invocation -> {
            Topico topico = invocation.getArgument(0);
            topico.setId(1L);
            return topico;
        });

        assertDoesNotThrow(() -> {
            topicoService.salvarTopico(topicoRequestDTO);
        });

        verify(usuarioClient).buscarUsuario(1L);
        verify(forumRepository).findById(1L);
        verify(topicoRepository).saveAndFlush(argThat(topico ->
                topico.getTitulo().equals("Threads em Java") &&
                        topico.getDescricao().equals("Como usar threads") &&
                        topico.getForum().getId().equals(1L)
        ));
    }

    @Test
    @DisplayName("Deve criar tópico quando usuário for ALUNO_VETERANO")
    void deveCriarTopicoQuandoUsuarioForAlunoVeterano() {
        usuarioDTO.setTipo("ALUNO_VETERANO");
        when(usuarioClient.buscarUsuario(1L)).thenReturn(usuarioDTO);
        when(forumRepository.findById(1L)).thenReturn(Optional.of(forum));
        when(topicoRepository.saveAndFlush(any(Topico.class))).thenAnswer(invocation -> {
            Topico topico = invocation.getArgument(0);
            topico.setId(1L);
            return topico;
        });

        assertDoesNotThrow(() -> {
            topicoService.salvarTopico(topicoRequestDTO);
        });

        verify(usuarioClient).buscarUsuario(1L);
        verify(forumRepository).findById(1L);
        verify(topicoRepository).saveAndFlush(any(Topico.class));
    }

    @Test
    @DisplayName("Deve lançar exceção quando fórum não for encontrado")
    void deveLancarExcecaoQuandoForumNaoForEncontrado() {
        usuarioDTO.setTipo("PROFESSOR");
        when(usuarioClient.buscarUsuario(1L)).thenReturn(usuarioDTO);
        when(forumRepository.findById(1L)).thenReturn(Optional.empty());

        // Act & Assert
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            topicoService.salvarTopico(topicoRequestDTO);
        });

        assertEquals("Fórum não encontrado", exception.getMessage());
        verify(usuarioClient).buscarUsuario(1L);
        verify(forumRepository).findById(1L);
        verify(topicoRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Deve listar todos os tópicos")
    void deveListarTodosOsTopicos() {
        Topico topico1 = Topico.builder()
                .id(1L)
                .titulo("Threads em Java")
                .descricao("Como usar threads")
                .build();

        Topico topico2 = Topico.builder()
                .id(2L)
                .titulo("Streams em Java")
                .descricao("Como usar streams")
                .build();

        when(topicoRepository.findAll()).thenReturn(Arrays.asList(topico1, topico2));

        List<TopicoResponseDTO> resultado = topicoService.listarTopicos();

        assertNotNull(resultado);
        assertEquals(2, resultado.size());
        assertEquals("Threads em Java", resultado.get(0).getTitulo());
        assertEquals("Streams em Java", resultado.get(1).getTitulo());
        verify(topicoRepository).findAll();
    }

    @Test
    @DisplayName("Deve buscar tópico por ID com sucesso")
    void deveBuscarTopicoPorIdComSucesso() {
        Topico topico = Topico.builder()
                .id(1L)
                .titulo("Threads em Java")
                .descricao("Como usar threads")
                .forum(forum)
                .build();

        when(topicoRepository.findById(1L)).thenReturn(Optional.of(topico));

        TopicoResponseDTO resultado = topicoService.buscarTopicoPorId(1L);

        assertNotNull(resultado);
        assertEquals(1L, resultado.getId());
        assertEquals("Threads em Java", resultado.getTitulo());
        assertEquals("Como usar threads", resultado.getDescricao());
        verify(topicoRepository).findById(1L);
    }

    @Test
    @DisplayName("Deve lançar exceção ao buscar tópico inexistente")
    void deveLancarExcecaoAoBuscarTopicoInexistente() {
        when(topicoRepository.findById(999L)).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            topicoService.buscarTopicoPorId(999L);
        });

        assertEquals("Tópico não encontrado", exception.getMessage());
        verify(topicoRepository).findById(999L);
    }

    @Test
    @DisplayName("Deve atualizar tópico com sucesso")
    void deveAtualizarTopicoComSucesso() {
        Topico topicoExistente = Topico.builder()
                .id(1L)
                .titulo("Threads em Java")
                .descricao("Como usar threads")
                .forum(forum)
                .build();

        TopicoRequestDTO dtoAtualizado = new TopicoRequestDTO();
        dtoAtualizado.setTitulo("Threads Avançado");
        dtoAtualizado.setDescricao("Threads avançadas");

        when(topicoRepository.findById(1L)).thenReturn(Optional.of(topicoExistente));


        when(topicoRepository.saveAndFlush(any(Topico.class))).thenReturn(topicoExistente);

        assertDoesNotThrow(() -> {
            topicoService.atualizarTopico(1L, dtoAtualizado);
        });

        verify(topicoRepository).findById(1L);
        verify(topicoRepository).saveAndFlush(argThat(topico ->
                topico.getTitulo().equals("Threads Avançado") &&
                        topico.getDescricao().equals("Threads avançadas")
        ));
    }

    @Test
    @DisplayName("Deve buscar tópicos por fórum")
    void deveBuscarTopicosPorForum() {
        Topico topico1 = Topico.builder()
                .id(1L)
                .titulo("Threads em Java")
                .forum(forum)
                .build();

        Topico topico2 = Topico.builder()
                .id(2L)
                .titulo("Streams em Java")
                .forum(forum)
                .build();

        when(forumRepository.existsById(1L)).thenReturn(true);
        when(topicoRepository.findByForumId(1L)).thenReturn(Arrays.asList(topico1, topico2));

        List<TopicoResponseDTO> resultado = topicoService.buscarTopicosPorForum(1L);

        assertNotNull(resultado);
        assertEquals(2, resultado.size());
        verify(forumRepository).existsById(1L);
        verify(topicoRepository).findByForumId(1L);
    }

    @Test
    @DisplayName("Deve lançar exceção ao buscar tópicos por fórum inexistente")
    void deveLancarExcecaoAoBuscarTopicosPorForumInexistente() {
        when(forumRepository.existsById(999L)).thenReturn(false);

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            topicoService.buscarTopicosPorForum(999L);
        });

        assertEquals("Fórum não encontrado", exception.getMessage());
        verify(forumRepository).existsById(999L);
        verify(topicoRepository, never()).findByForumId(any());
    }

    @Test
    @DisplayName("Deve deletar tópico com sucesso")
    void deveDeletarTopicoComSucesso() {
        when(topicoRepository.existsById(1L)).thenReturn(true);
        doNothing().when(topicoRepository).deleteById(1L);

        assertDoesNotThrow(() -> {
            topicoService.deletarTopicoPorId(1L);
        });

        verify(topicoRepository).existsById(1L);
        verify(topicoRepository).deleteById(1L);
    }

    @Test
    @DisplayName("Deve lançar exceção ao deletar tópico inexistente")
    void deveLancarExcecaoAoDeletarTopicoInexistente() {
        when(topicoRepository.existsById(999L)).thenReturn(false);

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            topicoService.deletarTopicoPorId(999L);
        });

        assertEquals("Tópico não encontrado", exception.getMessage());
        verify(topicoRepository).existsById(999L);
        verify(topicoRepository, never()).deleteById(any());
    }
}