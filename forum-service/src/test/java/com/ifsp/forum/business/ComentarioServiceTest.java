package com.ifsp.forum.business;

import com.ifsp.forum.client.UsuarioClient;
import com.ifsp.forum.dto.ComentarioRequestDTO;
import com.ifsp.forum.dto.ComentarioResponseDTO;
import com.ifsp.forum.dto.UsuarioIntegrationDTO;
import com.ifsp.forum.entidys.Comentario;
import com.ifsp.forum.entidys.Post;
import com.ifsp.forum.repository.ComentarioRepository;
import com.ifsp.forum.repository.PostRepository;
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
@DisplayName("Testes do ComentarioService - Regras de Negócio")
class ComentarioServiceTest {

    @Mock
    private ComentarioRepository comentarioRepository;

    @Mock
    private PostRepository postRepository;

    @Mock
    private UsuarioClient usuarioClient;

    @InjectMocks
    private ComentarioService comentarioService;

    private ComentarioRequestDTO comentarioRequestDTO;
    private Post post;

    @BeforeEach
    void setUp() {
        comentarioRequestDTO = new ComentarioRequestDTO();
        comentarioRequestDTO.setMensagem("Ótimo post!");
        comentarioRequestDTO.setPostId(1L);
        comentarioRequestDTO.setUsuarioId(1L);

        post = Post.builder()
                .id(1L)
                .conteudo("Conteúdo do post")
                .descricao("Descrição do post")
                .usuarioId(1L)
                .build();
    }

    @Test
    @DisplayName("Deve lançar exceção quando post não for encontrado")
    void deveLancarExcecaoQuandoPostNaoForEncontrado() {

        when(postRepository.findById(1L)).thenReturn(Optional.empty());


        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            comentarioService.salvarComentario(comentarioRequestDTO);
        });

        assertEquals("Post não encontrado", exception.getMessage());
        verify(postRepository).findById(1L);
        verify(usuarioClient, never()).buscarUsuario(any());
        verify(comentarioRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Deve lançar exceção quando usuário não for encontrado")
    void deveLancarExcecaoQuandoUsuarioNaoForEncontrado() {
        when(postRepository.findById(1L)).thenReturn(Optional.of(post));
        when(usuarioClient.buscarUsuario(1L))
                .thenThrow(FeignException.NotFound.class);

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            comentarioService.salvarComentario(comentarioRequestDTO);
        });

        assertEquals("Usuário não encontrado.", exception.getMessage());
        verify(postRepository).findById(1L);
        verify(usuarioClient).buscarUsuario(1L);
        verify(comentarioRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Deve lançar exceção quando houver erro ao validar usuário")
    void deveLancarExcecaoQuandoHouverErroAoValidarUsuario() {

        when(postRepository.findById(1L)).thenReturn(Optional.of(post));
        when(usuarioClient.buscarUsuario(1L))
                .thenThrow(new RuntimeException("Erro de conexão"));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            comentarioService.salvarComentario(comentarioRequestDTO);
        });

        assertEquals("Erro ao validar usuário.", exception.getMessage());
        verify(postRepository).findById(1L);
        verify(usuarioClient).buscarUsuario(1L);
        verify(comentarioRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Deve criar comentário com sucesso quando post e usuário existirem")
    void deveCriarComentarioComSucesso() {

        UsuarioIntegrationDTO usuarioDTO = new UsuarioIntegrationDTO();
        usuarioDTO.setId(1L);
        usuarioDTO.setNome("Usuário Teste");
        usuarioDTO.setEmail("usuario@teste.com");
        usuarioDTO.setTipo("ALUNO");

        when(postRepository.findById(1L)).thenReturn(Optional.of(post));
        when(usuarioClient.buscarUsuario(1L)).thenReturn(usuarioDTO);
        when(comentarioRepository.saveAndFlush(any(Comentario.class))).thenAnswer(invocation -> {
            Comentario comentario = invocation.getArgument(0);
            comentario.setId(1L);
            return comentario;
        });

        assertDoesNotThrow(() -> {
            comentarioService.salvarComentario(comentarioRequestDTO);
        });

        verify(postRepository).findById(1L);
        verify(usuarioClient).buscarUsuario(1L);
        verify(comentarioRepository).saveAndFlush(argThat(comentario ->
                comentario.getMensagem().equals("Ótimo post!") &&
                comentario.getPost().getId().equals(1L) &&
                comentario.getUsuarioId().equals(1L)
        ));
    }

    @Test
    @DisplayName("Deve listar comentários por post com sucesso")
    void deveListarComentariosPorPostComSucesso() {
        Comentario comentario1 = Comentario.builder()
                .id(1L)
                .mensagem("Comentário 1")
                .post(post)
                .usuarioId(1L)
                .build();

        Comentario comentario2 = Comentario.builder()
                .id(2L)
                .mensagem("Comentário 2")
                .post(post)
                .usuarioId(2L)
                .build();

        when(postRepository.existsById(1L)).thenReturn(true);
        when(comentarioRepository.findByPostId(1L)).thenReturn(Arrays.asList(comentario1, comentario2));

        List<ComentarioResponseDTO> resultado = comentarioService.listarComentariosPorPost(1L);

        assertNotNull(resultado);
        assertEquals(2, resultado.size());
        assertEquals("Comentário 1", resultado.get(0).getMensagem());
        assertEquals("Comentário 2", resultado.get(1).getMensagem());
        verify(postRepository).existsById(1L);
        verify(comentarioRepository).findByPostId(1L);
    }

    @Test
    @DisplayName("Deve lançar exceção ao listar comentários de post inexistente")
    void deveLancarExcecaoAoListarComentariosDePostInexistente() {
        when(postRepository.existsById(999L)).thenReturn(false);

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            comentarioService.listarComentariosPorPost(999L);
        });

        assertEquals("Post não encontrado", exception.getMessage());
        verify(postRepository).existsById(999L);
        verify(comentarioRepository, never()).findByPostId(any());
    }

    @Test
    @DisplayName("Deve atualizar comentário com sucesso")
    void deveAtualizarComentarioComSucesso() {
        Comentario comentarioExistente = Comentario.builder()
                .id(1L)
                .mensagem("Mensagem original")
                .post(post)
                .usuarioId(1L)
                .build();

        ComentarioRequestDTO dtoAtualizado = new ComentarioRequestDTO();
        dtoAtualizado.setMensagem("Mensagem atualizada");

        when(comentarioRepository.findById(1L)).thenReturn(Optional.of(comentarioExistente));
        when(comentarioRepository.saveAndFlush(any(Comentario.class))).thenReturn(comentarioExistente);

        assertDoesNotThrow(() -> {
            comentarioService.atualizarComentario(1L, dtoAtualizado);
        });

        verify(comentarioRepository).findById(1L);
        verify(comentarioRepository).saveAndFlush(argThat(comentario ->
                comentario.getMensagem().equals("Mensagem atualizada")
        ));
    }

    @Test
    @DisplayName("Deve lançar exceção ao atualizar comentário inexistente")
    void deveLancarExcecaoAoAtualizarComentarioInexistente() {
        ComentarioRequestDTO dto = new ComentarioRequestDTO();
        when(comentarioRepository.findById(999L)).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            comentarioService.atualizarComentario(999L, dto);
        });

        assertEquals("Comentário não encontrado", exception.getMessage());
        verify(comentarioRepository).findById(999L);
        verify(comentarioRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Deve deletar comentário com sucesso")
    void deveDeletarComentarioComSucesso() {
        when(comentarioRepository.existsById(1L)).thenReturn(true);
        doNothing().when(comentarioRepository).deleteById(1L);

        assertDoesNotThrow(() -> {
            comentarioService.deletarComentario(1L);
        });

        verify(comentarioRepository).existsById(1L);
        verify(comentarioRepository).deleteById(1L);
    }

    @Test
    @DisplayName("Deve lançar exceção ao deletar comentário inexistente")
    void deveLancarExcecaoAoDeletarComentarioInexistente() {
        when(comentarioRepository.existsById(999L)).thenReturn(false);

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            comentarioService.deletarComentario(999L);
        });

        assertEquals("Comentário não encontrado", exception.getMessage());
        verify(comentarioRepository).existsById(999L);
        verify(comentarioRepository, never()).deleteById(any());
    }
}

