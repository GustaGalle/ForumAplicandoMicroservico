package com.ifsp.forum.business;

import com.ifsp.forum.client.UsuarioClient;
import com.ifsp.forum.dto.ForumRequestDTO;
import com.ifsp.forum.dto.ForumResponseDTO;
import com.ifsp.forum.dto.UsuarioIntegrationDTO;
import com.ifsp.forum.entidys.Forum;
import com.ifsp.forum.repository.ForumRepository;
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
@DisplayName("Testes do ForumService - Regras de Negócio")
class ForumServiceTest {

    @Mock
    private ForumRepository forumRepository;

    @Mock
    private UsuarioClient usuarioClient;

    @InjectMocks
    private ForumService forumService;

    private ForumRequestDTO forumRequestDTO;
    private UsuarioIntegrationDTO usuarioDTO;

    @BeforeEach
    void setUp() {
        forumRequestDTO = new ForumRequestDTO();
        forumRequestDTO.setNome("Java Básico");
        forumRequestDTO.setDescricao("Discussões sobre Java");
        forumRequestDTO.setUsuarioId(1L);

        usuarioDTO = new UsuarioIntegrationDTO();
        usuarioDTO.setId(1L);
        usuarioDTO.setNome("Professor Teste");
        usuarioDTO.setEmail("professor@teste.com");
    }

    @Test
    @DisplayName("Deve lançar exceção quando usuarioId for nulo")
    void deveLancarExcecaoQuandoUsuarioIdForNulo() {
        
        forumRequestDTO.setUsuarioId(null);

        
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            forumService.salvarForum(forumRequestDTO);
        });

        assertEquals("ID do usuário é obrigatório para criar um fórum", exception.getMessage());
        verify(usuarioClient, never()).buscarUsuario(any());
        verify(forumRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Deve lançar exceção quando usuário não for encontrado")
    void deveLancarExcecaoQuandoUsuarioNaoForEncontrado() {
        
        when(usuarioClient.buscarUsuario(1L))
                .thenThrow(FeignException.NotFound.class);

        
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            forumService.salvarForum(forumRequestDTO);
        });

        assertEquals("Usuário não encontrado.", exception.getMessage());
        verify(usuarioClient).buscarUsuario(1L);
        verify(forumRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Deve lançar exceção quando houver erro de comunicação com serviço de usuários")
    void deveLancarExcecaoQuandoHouverErroDeComunicacao() {
        
        when(usuarioClient.buscarUsuario(1L))
                .thenThrow(new RuntimeException("Erro de conexão"));

        
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            forumService.salvarForum(forumRequestDTO);
        });

        assertEquals("Erro ao comunicar com serviço de usuários.", exception.getMessage());
        verify(usuarioClient).buscarUsuario(1L);
        verify(forumRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Deve lançar exceção quando usuário ALUNO tentar criar fórum")
    void deveLancarExcecaoQuandoAlunoTentarCriarForum() {
        
        usuarioDTO.setTipo("ALUNO");
        when(usuarioClient.buscarUsuario(1L)).thenReturn(usuarioDTO);

        
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            forumService.salvarForum(forumRequestDTO);
        });

        assertEquals("Usuário sem permissão para criar Fóruns.", exception.getMessage());
        verify(usuarioClient).buscarUsuario(1L);
        verify(forumRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Deve lançar exceção quando usuário ALUNO_VETERANO tentar criar fórum")
    void deveLancarExcecaoQuandoAlunoVeteranoTentarCriarForum() {
        
        usuarioDTO.setTipo("ALUNO_VETERANO");
        when(usuarioClient.buscarUsuario(1L)).thenReturn(usuarioDTO);

        
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            forumService.salvarForum(forumRequestDTO);
        });

        assertEquals("Usuário sem permissão para criar Fóruns.", exception.getMessage());
        verify(usuarioClient).buscarUsuario(1L);
        verify(forumRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Deve criar fórum quando usuário for PROFESSOR")
    void deveCriarForumQuandoUsuarioForProfessor() {
        
        usuarioDTO.setTipo("PROFESSOR");
        when(usuarioClient.buscarUsuario(1L)).thenReturn(usuarioDTO);
        when(forumRepository.saveAndFlush(any(Forum.class))).thenAnswer(invocation -> {
            Forum forum = invocation.getArgument(0);
            forum.setId(1L);
            return forum;
        });

        // Act
        assertDoesNotThrow(() -> {
            forumService.salvarForum(forumRequestDTO);
        });

        // Assert
        verify(usuarioClient).buscarUsuario(1L);
        verify(forumRepository).saveAndFlush(argThat(forum ->
                forum.getNome().equals("Java Básico") &&
                forum.getDescricao().equals("Discussões sobre Java") &&
                forum.getUsuariosIds().contains(1L)
        ));
    }

    @Test
    @DisplayName("Deve criar fórum quando usuário for ADMIN")
    void deveCriarForumQuandoUsuarioForAdmin() {
        
        usuarioDTO.setTipo("ADMIN");
        when(usuarioClient.buscarUsuario(1L)).thenReturn(usuarioDTO);
        when(forumRepository.saveAndFlush(any(Forum.class))).thenAnswer(invocation -> {
            Forum forum = invocation.getArgument(0);
            forum.setId(1L);
            return forum;
        });

        // Act
        assertDoesNotThrow(() -> {
            forumService.salvarForum(forumRequestDTO);
        });

        // Assert
        verify(usuarioClient).buscarUsuario(1L);
        verify(forumRepository).saveAndFlush(any(Forum.class));
    }

    @Test
    @DisplayName("Deve criar fórum quando usuário for professor (case insensitive)")
    void deveCriarForumQuandoUsuarioForProfessorCaseInsensitive() {
        
        usuarioDTO.setTipo("professor"); // lowercase
        when(usuarioClient.buscarUsuario(1L)).thenReturn(usuarioDTO);
        when(forumRepository.saveAndFlush(any(Forum.class))).thenAnswer(invocation -> {
            Forum forum = invocation.getArgument(0);
            forum.setId(1L);
            return forum;
        });

        // Act
        assertDoesNotThrow(() -> {
            forumService.salvarForum(forumRequestDTO);
        });

        // Assert
        verify(usuarioClient).buscarUsuario(1L);
        verify(forumRepository).saveAndFlush(any(Forum.class));
    }

    @Test
    @DisplayName("Deve listar todos os fóruns")
    void deveListarTodosOsForuns() {
        
        Forum forum1 = Forum.builder()
                .id(1L)
                .nome("Java Básico")
                .descricao("Discussões sobre Java")
                .build();

        Forum forum2 = Forum.builder()
                .id(2L)
                .nome("Python Avançado")
                .descricao("Tópicos avançados")
                .build();

        when(forumRepository.findAll()).thenReturn(Arrays.asList(forum1, forum2));

        // Act
        List<ForumResponseDTO> resultado = forumService.listarForuns();

        // Assert
        assertNotNull(resultado);
        assertEquals(2, resultado.size());
        assertEquals("Java Básico", resultado.get(0).getNome());
        assertEquals("Python Avançado", resultado.get(1).getNome());
        verify(forumRepository).findAll();
    }

    @Test
    @DisplayName("Deve buscar fórum por ID com sucesso")
    void deveBuscarForumPorIdComSucesso() {
        
        Forum forum = Forum.builder()
                .id(1L)
                .nome("Java Básico")
                .descricao("Discussões sobre Java")
                .build();

        when(forumRepository.findById(1L)).thenReturn(Optional.of(forum));

        // Act
        ForumResponseDTO resultado = forumService.buscarForumPorId(1L);

        // Assert
        assertNotNull(resultado);
        assertEquals(1L, resultado.getId());
        assertEquals("Java Básico", resultado.getNome());
        assertEquals("Discussões sobre Java", resultado.getDescricao());
        verify(forumRepository).findById(1L);
    }

    @Test
    @DisplayName("Deve lançar exceção ao buscar fórum inexistente")
    void deveLancarExcecaoAoBuscarForumInexistente() {
        
        when(forumRepository.findById(999L)).thenReturn(Optional.empty());

        
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            forumService.buscarForumPorId(999L);
        });

        assertEquals("Fórum não encontrado", exception.getMessage());
        verify(forumRepository).findById(999L);
    }

    @Test
    @DisplayName("Deve atualizar fórum com sucesso")
    void deveAtualizarForumComSucesso() {
        
        Forum forumExistente = Forum.builder()
                .id(1L)
                .nome("Java Básico")
                .descricao("Discussões sobre Java")
                .build();

        ForumRequestDTO dtoAtualizado = new ForumRequestDTO();
        dtoAtualizado.setNome("Java Avançado");
        dtoAtualizado.setDescricao("Discussões avançadas sobre Java");

        when(forumRepository.findById(1L)).thenReturn(Optional.of(forumExistente));
        when(forumRepository.saveAndFlush(any(Forum.class))).thenReturn(forumExistente);

        // Act
        assertDoesNotThrow(() -> {
            forumService.atualizarForum(1L, dtoAtualizado);
        });

        // Assert
        verify(forumRepository).findById(1L);
        verify(forumRepository).saveAndFlush(argThat(forum ->
                forum.getNome().equals("Java Avançado") &&
                forum.getDescricao().equals("Discussões avançadas sobre Java")
        ));
    }

    @Test
    @DisplayName("Deve lançar exceção ao atualizar fórum inexistente")
    void deveLancarExcecaoAoAtualizarForumInexistente() {
        
        ForumRequestDTO dto = new ForumRequestDTO();
        when(forumRepository.findById(999L)).thenReturn(Optional.empty());

        
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            forumService.atualizarForum(999L, dto);
        });

        assertEquals("Fórum não encontrado", exception.getMessage());
        verify(forumRepository).findById(999L);
        verify(forumRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Deve deletar fórum com sucesso")
    void deveDeletarForumComSucesso() {
        
        when(forumRepository.existsById(1L)).thenReturn(true);
        doNothing().when(forumRepository).deleteById(1L);

        // Act
        assertDoesNotThrow(() -> {
            forumService.deletarForum(1L);
        });

        // Assert
        verify(forumRepository).existsById(1L);
        verify(forumRepository).deleteById(1L);
    }

    @Test
    @DisplayName("Deve lançar exceção ao deletar fórum inexistente")
    void deveLancarExcecaoAoDeletarForumInexistente() {
        
        when(forumRepository.existsById(999L)).thenReturn(false);

        
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            forumService.deletarForum(999L);
        });

        assertEquals("Fórum não encontrado", exception.getMessage());
        verify(forumRepository).existsById(999L);
        verify(forumRepository, never()).deleteById(any());
    }
}

