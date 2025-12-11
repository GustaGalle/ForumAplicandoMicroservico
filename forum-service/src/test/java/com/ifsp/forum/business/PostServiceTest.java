package com.ifsp.forum.business;

import com.ifsp.forum.client.UsuarioClient;
import com.ifsp.forum.dto.PostRequestDTO;
import com.ifsp.forum.dto.PostResponseDTO;
import com.ifsp.forum.dto.UsuarioIntegrationDTO;
import com.ifsp.forum.entidys.Post;
import com.ifsp.forum.entidys.Topico;
import com.ifsp.forum.repository.PostRepository;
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
@DisplayName("Testes do PostService - Regras de Negócio")
class PostServiceTest {

    @Mock
    private PostRepository postRepository;

    @Mock
    private TopicoRepository topicoRepository;

    @Mock
    private UsuarioClient usuarioClient;

    @InjectMocks
    private PostService postService;

    private PostRequestDTO postRequestDTO;
    private Topico topico;

    @BeforeEach
    void setUp() {
        postRequestDTO = new PostRequestDTO();
        postRequestDTO.setConteudo("Conteúdo do post");
        postRequestDTO.setDescricao("Descrição do post");
        postRequestDTO.setTopicoId(1L);
        postRequestDTO.setUsuarioId(1L);

        topico = Topico.builder()
                .id(1L)
                .titulo("Threads em Java")
                .descricao("Como usar threads")
                .build();
    }

    @Test
    @DisplayName("Deve lançar exceção quando tópico não for encontrado")
    void deveLancarExcecaoQuandoTopicoNaoForEncontrado() {
        
        when(topicoRepository.findById(1L)).thenReturn(Optional.empty());

        
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            postService.salvarPost(postRequestDTO);
        });

        assertEquals("Tópico não encontrado", exception.getMessage());
        verify(topicoRepository).findById(1L);
        verify(usuarioClient, never()).buscarUsuario(any());
        verify(postRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Deve lançar exceção quando usuário não for encontrado")
    void deveLancarExcecaoQuandoUsuarioNaoForEncontrado() {
        
        when(topicoRepository.findById(1L)).thenReturn(Optional.of(topico));
        when(usuarioClient.buscarUsuario(1L))
                .thenThrow(FeignException.NotFound.class);

        
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            postService.salvarPost(postRequestDTO);
        });

        assertEquals("Usuário não encontrado no sistema principal.", exception.getMessage());
        verify(topicoRepository).findById(1L);
        verify(usuarioClient).buscarUsuario(1L);
        verify(postRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Deve lançar exceção quando houver erro de comunicação ao validar usuário")
    void deveLancarExcecaoQuandoHouverErroDeComunicacao() {
        
        when(topicoRepository.findById(1L)).thenReturn(Optional.of(topico));
        when(usuarioClient.buscarUsuario(1L))
                .thenThrow(new RuntimeException("Erro de conexão"));

        
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            postService.salvarPost(postRequestDTO);
        });

        assertEquals("Erro de comunicação ao validar usuário.", exception.getMessage());
        verify(topicoRepository).findById(1L);
        verify(usuarioClient).buscarUsuario(1L);
        verify(postRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Deve criar post com sucesso quando tópico e usuário existirem")
    void deveCriarPostComSucesso() {
        
        UsuarioIntegrationDTO usuarioDTO = new UsuarioIntegrationDTO();
        usuarioDTO.setId(1L);
        usuarioDTO.setNome("Usuário Teste");
        usuarioDTO.setEmail("usuario@teste.com");
        usuarioDTO.setTipo("ALUNO");

        when(topicoRepository.findById(1L)).thenReturn(Optional.of(topico));
        when(usuarioClient.buscarUsuario(1L)).thenReturn(usuarioDTO);
        when(postRepository.saveAndFlush(any(Post.class))).thenAnswer(invocation -> {
            Post post = invocation.getArgument(0);
            post.setId(1L);
            return post;
        });

        // Act
        assertDoesNotThrow(() -> {
            postService.salvarPost(postRequestDTO);
        });

        // Assert
        verify(topicoRepository).findById(1L);
        verify(usuarioClient).buscarUsuario(1L);
        verify(postRepository).saveAndFlush(argThat(post ->
                post.getConteudo().equals("Conteúdo do post") &&
                post.getDescricao().equals("Descrição do post") &&
                post.getTopico().getId().equals(1L) &&
                post.getUsuarioId().equals(1L)
        ));
    }

    @Test
    @DisplayName("Deve buscar post por ID com sucesso")
    void deveBuscarPostPorIdComSucesso() {
        
        Post post = Post.builder()
                .id(1L)
                .conteudo("Conteúdo do post")
                .descricao("Descrição do post")
                .topico(topico)
                .usuarioId(1L)
                .build();

        when(postRepository.findById(1L)).thenReturn(Optional.of(post));

        // Act
        PostResponseDTO resultado = postService.buscarPostPorId(1L);

        // Assert
        assertNotNull(resultado);
        assertEquals(1L, resultado.getId());
        assertEquals("Conteúdo do post", resultado.getConteudo());
        assertEquals("Descrição do post", resultado.getDescricao());
        assertEquals(1L, resultado.getTopicoId());
        assertEquals(1L, resultado.getUsuarioId());
        verify(postRepository).findById(1L);
    }

    @Test
    @DisplayName("Deve lançar exceção ao buscar post inexistente")
    void deveLancarExcecaoAoBuscarPostInexistente() {
        
        when(postRepository.findById(999L)).thenReturn(Optional.empty());

        
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            postService.buscarPostPorId(999L);
        });

        assertEquals("Post não encontrado", exception.getMessage());
        verify(postRepository).findById(999L);
    }

    @Test
    @DisplayName("Deve listar todos os posts")
    void deveListarTodosOsPosts() {
        
        Post post1 = Post.builder()
                .id(1L)
                .conteudo("Post 1")
                .topico(topico)
                .usuarioId(1L)
                .build();

        Post post2 = Post.builder()
                .id(2L)
                .conteudo("Post 2")
                .topico(topico)
                .usuarioId(2L)
                .build();

        when(postRepository.findAll()).thenReturn(Arrays.asList(post1, post2));

        // Act
        List<PostResponseDTO> resultado = postService.listarPosts();

        // Assert
        assertNotNull(resultado);
        assertEquals(2, resultado.size());
        assertEquals("Post 1", resultado.get(0).getConteudo());
        assertEquals("Post 2", resultado.get(1).getConteudo());
        verify(postRepository).findAll();
    }

    @Test
    @DisplayName("Deve atualizar post com sucesso")
    void deveAtualizarPostComSucesso() {
        
        Post postExistente = Post.builder()
                .id(1L)
                .conteudo("Conteúdo original")
                .descricao("Descrição original")
                .topico(topico)
                .usuarioId(1L)
                .build();

        PostRequestDTO dtoAtualizado = new PostRequestDTO();
        dtoAtualizado.setConteudo("Conteúdo atualizado");
        dtoAtualizado.setDescricao("Descrição atualizada");

        when(postRepository.findById(1L)).thenReturn(Optional.of(postExistente));
        when(postRepository.saveAndFlush(any(Post.class))).thenReturn(postExistente);

        // Act
        assertDoesNotThrow(() -> {
            postService.atualizarPost(1L, dtoAtualizado);
        });

        // Assert
        verify(postRepository).findById(1L);
        verify(postRepository).saveAndFlush(argThat(post ->
                post.getConteudo().equals("Conteúdo atualizado") &&
                post.getDescricao().equals("Descrição atualizada")
        ));
    }

    @Test
    @DisplayName("Deve lançar exceção ao atualizar post inexistente")
    void deveLancarExcecaoAoAtualizarPostInexistente() {
        
        PostRequestDTO dto = new PostRequestDTO();
        when(postRepository.findById(999L)).thenReturn(Optional.empty());

        
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            postService.atualizarPost(999L, dto);
        });

        assertEquals("Post não encontrado", exception.getMessage());
        verify(postRepository).findById(999L);
        verify(postRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Deve deletar post com sucesso")
    void deveDeletarPostComSucesso() {
        
        when(postRepository.existsById(1L)).thenReturn(true);
        doNothing().when(postRepository).deleteById(1L);

        // Act
        assertDoesNotThrow(() -> {
            postService.deletarPostPorId(1L);
        });

        // Assert
        verify(postRepository).existsById(1L);
        verify(postRepository).deleteById(1L);
    }

    @Test
    @DisplayName("Deve lançar exceção ao deletar post inexistente")
    void deveLancarExcecaoAoDeletarPostInexistente() {
        
        when(postRepository.existsById(999L)).thenReturn(false);

        
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            postService.deletarPostPorId(999L);
        });

        assertEquals("Post com ID 999 não encontrado.", exception.getMessage());
        verify(postRepository).existsById(999L);
        verify(postRepository, never()).deleteById(any());
    }

    @Test
    @DisplayName("Deve buscar posts por tópico")
    void deveBuscarPostsPorTopico() {
        
        Post post1 = Post.builder()
                .id(1L)
                .conteudo("Post 1")
                .topico(topico)
                .usuarioId(1L)
                .build();

        Post post2 = Post.builder()
                .id(2L)
                .conteudo("Post 2")
                .topico(topico)
                .usuarioId(2L)
                .build();

        when(postRepository.findByTopicoId(1L)).thenReturn(Arrays.asList(post1, post2));

        // Act
        List<PostResponseDTO> resultado = postService.buscarPostsPorTopico(1L);

        // Assert
        assertNotNull(resultado);
        assertEquals(2, resultado.size());
        verify(postRepository).findByTopicoId(1L);
    }

    @Test
    @DisplayName("Deve buscar posts por usuário")
    void deveBuscarPostsPorUsuario() {
        
        Post post1 = Post.builder()
                .id(1L)
                .conteudo("Post 1")
                .topico(topico)
                .usuarioId(1L)
                .build();

        Post post2 = Post.builder()
                .id(2L)
                .conteudo("Post 2")
                .topico(topico)
                .usuarioId(1L)
                .build();

        when(postRepository.findByUsuarioId(1L)).thenReturn(Arrays.asList(post1, post2));

        // Act
        List<PostResponseDTO> resultado = postService.buscarPostsPorUsuario(1L);

        // Assert
        assertNotNull(resultado);
        assertEquals(2, resultado.size());
        verify(postRepository).findByUsuarioId(1L);
    }
}

