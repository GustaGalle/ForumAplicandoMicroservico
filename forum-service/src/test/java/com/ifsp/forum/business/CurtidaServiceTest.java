package com.ifsp.forum.business;

import com.ifsp.forum.client.UsuarioClient;
import com.ifsp.forum.dto.CurtidaRequestDTO;
import com.ifsp.forum.dto.UsuarioIntegrationDTO;
import com.ifsp.forum.entidys.Comentario;
import com.ifsp.forum.entidys.Curtida;
import com.ifsp.forum.entidys.Post;
import com.ifsp.forum.repository.ComentarioRepository;
import com.ifsp.forum.repository.CurtidaRepository;
import com.ifsp.forum.repository.PostRepository;
import feign.FeignException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Testes do CurtidaService - Regras de Negócio")
class CurtidaServiceTest {

    @Mock
    private CurtidaRepository curtidaRepository;

    @Mock
    private PostRepository postRepository;

    @Mock
    private ComentarioRepository comentarioRepository;

    @Mock
    private UsuarioClient usuarioClient;

    @InjectMocks
    private CurtidaService curtidaService;

    private CurtidaRequestDTO curtidaRequestDTO;
    private Post post;
    private Comentario comentario;

    @BeforeEach
    void setUp() {
        curtidaRequestDTO = new CurtidaRequestDTO();
        curtidaRequestDTO.setUsuarioId(1L);

        post = Post.builder()
                .id(1L)
                .conteudo("Conteúdo do post")
                .usuarioId(1L)
                .build();

        comentario = Comentario.builder()
                .id(1L)
                .mensagem("Comentário teste")
                .usuarioId(1L)
                .build();
    }

    @Test
    @DisplayName("Deve lançar exceção quando usuário não for encontrado ao curtir post")
    void deveLancarExcecaoQuandoUsuarioNaoForEncontradoAoCurtirPost() {
        
        curtidaRequestDTO.setPostId(1L);
        when(usuarioClient.buscarUsuario(1L))
                .thenThrow(FeignException.NotFound.class);

        
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            curtidaService.curtir(curtidaRequestDTO);
        });

        assertEquals("Usuário não encontrado.", exception.getMessage());
        verify(usuarioClient).buscarUsuario(1L);
        verify(postRepository, never()).findById(any());
        verify(curtidaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve lançar exceção quando post não for encontrado")
    void deveLancarExcecaoQuandoPostNaoForEncontrado() {
        
        curtidaRequestDTO.setPostId(1L);
        UsuarioIntegrationDTO usuarioDTO = new UsuarioIntegrationDTO();
        usuarioDTO.setId(1L);
        usuarioDTO.setTipo("ALUNO");

        when(usuarioClient.buscarUsuario(1L)).thenReturn(usuarioDTO);
        when(postRepository.findById(1L)).thenReturn(Optional.empty());

        
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            curtidaService.curtir(curtidaRequestDTO);
        });

        assertEquals("Post não encontrado", exception.getMessage());
        verify(usuarioClient).buscarUsuario(1L);
        verify(postRepository).findById(1L);
        verify(curtidaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve lançar exceção quando usuário já curtiu o post")
    void deveLancarExcecaoQuandoUsuarioJaCurtiuPost() {
        
        curtidaRequestDTO.setPostId(1L);
        UsuarioIntegrationDTO usuarioDTO = new UsuarioIntegrationDTO();
        usuarioDTO.setId(1L);
        usuarioDTO.setTipo("ALUNO");

        when(usuarioClient.buscarUsuario(1L)).thenReturn(usuarioDTO);
        when(postRepository.findById(1L)).thenReturn(Optional.of(post));
        when(curtidaRepository.existsByUsuarioIdAndPostId(1L, 1L)).thenReturn(true);

        
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            curtidaService.curtir(curtidaRequestDTO);
        });

        assertEquals("Usuário já curtiu este post", exception.getMessage());
        verify(usuarioClient).buscarUsuario(1L);
        verify(postRepository).findById(1L);
        verify(curtidaRepository).existsByUsuarioIdAndPostId(1L, 1L);
        verify(curtidaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve curtir post com sucesso")
    void deveCurtirPostComSucesso() {
        
        curtidaRequestDTO.setPostId(1L);
        UsuarioIntegrationDTO usuarioDTO = new UsuarioIntegrationDTO();
        usuarioDTO.setId(1L);
        usuarioDTO.setTipo("ALUNO");

        when(usuarioClient.buscarUsuario(1L)).thenReturn(usuarioDTO);
        when(postRepository.findById(1L)).thenReturn(Optional.of(post));
        when(curtidaRepository.existsByUsuarioIdAndPostId(1L, 1L)).thenReturn(false);
        when(curtidaRepository.save(any(Curtida.class))).thenAnswer(invocation -> {
            Curtida curtida = invocation.getArgument(0);
            curtida.setId(1L);
            return curtida;
        });

        // Act
        assertDoesNotThrow(() -> {
            curtidaService.curtir(curtidaRequestDTO);
        });

        // Assert
        verify(usuarioClient).buscarUsuario(1L);
        verify(postRepository).findById(1L);
        verify(curtidaRepository).existsByUsuarioIdAndPostId(1L, 1L);
        verify(curtidaRepository).save(argThat(curtida ->
                curtida.getUsuarioId().equals(1L) &&
                curtida.getPost().getId().equals(1L) &&
                curtida.getComentario() == null
        ));
    }

    @Test
    @DisplayName("Deve lançar exceção quando comentário não for encontrado")
    void deveLancarExcecaoQuandoComentarioNaoForEncontrado() {
        
        curtidaRequestDTO.setComentarioId(1L);
        UsuarioIntegrationDTO usuarioDTO = new UsuarioIntegrationDTO();
        usuarioDTO.setId(1L);
        usuarioDTO.setTipo("ALUNO");

        when(usuarioClient.buscarUsuario(1L)).thenReturn(usuarioDTO);
        when(comentarioRepository.findById(1L)).thenReturn(Optional.empty());

        
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            curtidaService.curtir(curtidaRequestDTO);
        });

        assertEquals("Comentário não encontrado", exception.getMessage());
        verify(usuarioClient).buscarUsuario(1L);
        verify(comentarioRepository).findById(1L);
        verify(curtidaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve lançar exceção quando usuário já curtiu o comentário")
    void deveLancarExcecaoQuandoUsuarioJaCurtiuComentario() {
        
        curtidaRequestDTO.setComentarioId(1L);
        UsuarioIntegrationDTO usuarioDTO = new UsuarioIntegrationDTO();
        usuarioDTO.setId(1L);
        usuarioDTO.setTipo("ALUNO");

        when(usuarioClient.buscarUsuario(1L)).thenReturn(usuarioDTO);
        when(comentarioRepository.findById(1L)).thenReturn(Optional.of(comentario));
        when(curtidaRepository.existsByUsuarioIdAndComentarioId(1L, 1L)).thenReturn(true);

        
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            curtidaService.curtir(curtidaRequestDTO);
        });

        assertEquals("Usuário já curtiu este comentário", exception.getMessage());
        verify(usuarioClient).buscarUsuario(1L);
        verify(comentarioRepository).findById(1L);
        verify(curtidaRepository).existsByUsuarioIdAndComentarioId(1L, 1L);
        verify(curtidaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve curtir comentário com sucesso")
    void deveCurtirComentarioComSucesso() {
        
        curtidaRequestDTO.setComentarioId(1L);
        UsuarioIntegrationDTO usuarioDTO = new UsuarioIntegrationDTO();
        usuarioDTO.setId(1L);
        usuarioDTO.setTipo("ALUNO");

        when(usuarioClient.buscarUsuario(1L)).thenReturn(usuarioDTO);
        when(comentarioRepository.findById(1L)).thenReturn(Optional.of(comentario));
        when(curtidaRepository.existsByUsuarioIdAndComentarioId(1L, 1L)).thenReturn(false);
        when(curtidaRepository.save(any(Curtida.class))).thenAnswer(invocation -> {
            Curtida curtida = invocation.getArgument(0);
            curtida.setId(1L);
            return curtida;
        });

        // Act
        assertDoesNotThrow(() -> {
            curtidaService.curtir(curtidaRequestDTO);
        });

        // Assert
        verify(usuarioClient).buscarUsuario(1L);
        verify(comentarioRepository).findById(1L);
        verify(curtidaRepository).existsByUsuarioIdAndComentarioId(1L, 1L);
        verify(curtidaRepository).save(argThat(curtida ->
                curtida.getUsuarioId().equals(1L) &&
                curtida.getComentario().getId().equals(1L) &&
                curtida.getPost() == null
        ));
    }

    @Test
    @DisplayName("Deve lançar exceção quando nem post nem comentário forem informados")
    void deveLancarExcecaoQuandoNemPostNemComentarioForemInformados() {
        
        // Não seta postId nem comentarioId
        UsuarioIntegrationDTO usuarioDTO = new UsuarioIntegrationDTO();
        usuarioDTO.setId(1L);
        usuarioDTO.setTipo("ALUNO");

        when(usuarioClient.buscarUsuario(1L)).thenReturn(usuarioDTO);

        
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            curtidaService.curtir(curtidaRequestDTO);
        });

        assertEquals("É necessário informar um Post ou Comentário para curtir.", exception.getMessage());
        verify(usuarioClient).buscarUsuario(1L);
        verify(postRepository, never()).findById(any());
        verify(comentarioRepository, never()).findById(any());
        verify(curtidaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve remover curtida com sucesso")
    void deveRemoverCurtidaComSucesso() {
        
        when(curtidaRepository.existsById(1L)).thenReturn(true);
        doNothing().when(curtidaRepository).deleteById(1L);

        // Act
        assertDoesNotThrow(() -> {
            curtidaService.removerCurtida(1L);
        });

        // Assert
        verify(curtidaRepository).existsById(1L);
        verify(curtidaRepository).deleteById(1L);
    }

    @Test
    @DisplayName("Deve lançar exceção ao remover curtida inexistente")
    void deveLancarExcecaoAoRemoverCurtidaInexistente() {
        
        when(curtidaRepository.existsById(999L)).thenReturn(false);

        
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            curtidaService.removerCurtida(999L);
        });

        assertEquals("Curtida não encontrada", exception.getMessage());
        verify(curtidaRepository).existsById(999L);
        verify(curtidaRepository, never()).deleteById(any());
    }
}

