package com.ifsp.forum.business;

import com.ifsp.forum.dto.UsuarioRequest;
import com.ifsp.forum.dto.UsuarioResponse;
import com.ifsp.forum.entidys.TipoUsuario;
import com.ifsp.forum.entidys.Usuario;
import com.ifsp.forum.repository.UsuarioRepository;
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
@DisplayName("Testes do UsuarioService - Regras de Negócio")
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private UsuarioService usuarioService;

    private UsuarioRequest usuarioRequest;
    private Usuario usuarioCriador;

    @BeforeEach
    void setUp() {
        usuarioRequest = new UsuarioRequest();
        usuarioRequest.setNome("Novo Usuário");
        usuarioRequest.setEmail("novo@teste.com");
        usuarioRequest.setPassword("senha123");
        usuarioRequest.setTipo(TipoUsuario.ALUNO);

        usuarioCriador = Usuario.builder()
                .id(1L)
                .nome("Professor Criador")
                .email("professor@teste.com")
                .tipo(TipoUsuario.PROFESSOR)
                .build();
    }

    @Test
    @DisplayName("Deve criar usuário quando usuarioCriadorId for nulo (criação sem validação)")
    void deveCriarUsuarioQuandoUsuarioCriadorIdForNulo() {
        // Arrange
        usuarioRequest.setUsuarioCriadorId(null);
        when(usuarioRepository.saveAndFlush(any(Usuario.class))).thenAnswer(invocation -> {
            Usuario usuario = invocation.getArgument(0);
            usuario.setId(1L);
            return usuario;
        });

        // Act
        assertDoesNotThrow(() -> {
            usuarioService.salvarUsuario(usuarioRequest);
        });

        // Assert
        verify(usuarioRepository, never()).findById(any());
        verify(usuarioRepository).saveAndFlush(argThat(usuario ->
                usuario.getNome().equals("Novo Usuário") &&
                usuario.getEmail().equals("novo@teste.com") &&
                usuario.getTipo() == TipoUsuario.ALUNO
        ));
    }

    @Test
    @DisplayName("Deve lançar exceção quando usuarioCriador não for encontrado")
    void deveLancarExcecaoQuandoUsuarioCriadorNaoForEncontrado() {
        // Arrange
        usuarioRequest.setUsuarioCriadorId(999L);
        when(usuarioRepository.findById(999L)).thenReturn(Optional.empty());

        // Act & Assert
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            usuarioService.salvarUsuario(usuarioRequest);
        });

        assertEquals("Usuário criador não encontrado", exception.getMessage());
        verify(usuarioRepository).findById(999L);
        verify(usuarioRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Deve lançar exceção quando ALUNO tentar criar usuário")
    void deveLancarExcecaoQuandoAlunoTentarCriarUsuario() {
        // Arrange
        usuarioRequest.setUsuarioCriadorId(1L);
        usuarioCriador.setTipo(TipoUsuario.ALUNO);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuarioCriador));

        // Act & Assert
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            usuarioService.salvarUsuario(usuarioRequest);
        });

        assertEquals("Apenas professores ou alunos veteranos podem criar usuários", exception.getMessage());
        verify(usuarioRepository).findById(1L);
        verify(usuarioRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Deve criar usuário quando PROFESSOR for o criador")
    void deveCriarUsuarioQuandoProfessorForOCriador() {
        // Arrange
        usuarioRequest.setUsuarioCriadorId(1L);
        usuarioCriador.setTipo(TipoUsuario.PROFESSOR);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuarioCriador));
        when(usuarioRepository.saveAndFlush(any(Usuario.class))).thenAnswer(invocation -> {
            Usuario usuario = invocation.getArgument(0);
            usuario.setId(2L);
            return usuario;
        });

        // Act
        assertDoesNotThrow(() -> {
            usuarioService.salvarUsuario(usuarioRequest);
        });

        // Assert
        verify(usuarioRepository).findById(1L);
        verify(usuarioRepository).saveAndFlush(any(Usuario.class));
    }

    @Test
    @DisplayName("Deve criar usuário quando ALUNO_VETERANO for o criador")
    void deveCriarUsuarioQuandoAlunoVeteranoForOCriador() {
        // Arrange
        usuarioRequest.setUsuarioCriadorId(1L);
        usuarioCriador.setTipo(TipoUsuario.ALUNO_VETERANO);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuarioCriador));
        when(usuarioRepository.saveAndFlush(any(Usuario.class))).thenAnswer(invocation -> {
            Usuario usuario = invocation.getArgument(0);
            usuario.setId(2L);
            return usuario;
        });

        // Act
        assertDoesNotThrow(() -> {
            usuarioService.salvarUsuario(usuarioRequest);
        });

        // Assert
        verify(usuarioRepository).findById(1L);
        verify(usuarioRepository).saveAndFlush(any(Usuario.class));
    }

    @Test
    @DisplayName("Deve usar ALUNO como tipo padrão quando tipo não for informado")
    void deveUsarAlunoComoTipoPadraoQuandoTipoNaoForInformado() {
        // Arrange
        usuarioRequest.setTipo(null);
        usuarioRequest.setUsuarioCriadorId(null);
        when(usuarioRepository.saveAndFlush(any(Usuario.class))).thenAnswer(invocation -> {
            Usuario usuario = invocation.getArgument(0);
            usuario.setId(1L);
            return usuario;
        });

        // Act
        assertDoesNotThrow(() -> {
            usuarioService.salvarUsuario(usuarioRequest);
        });

        // Assert
        verify(usuarioRepository).saveAndFlush(argThat(usuario ->
                usuario.getTipo() == TipoUsuario.ALUNO
        ));
    }

    @Test
    @DisplayName("Deve buscar usuário por ID com sucesso")
    void deveBuscarUsuarioPorIdComSucesso() {
        // Arrange
        Usuario usuario = Usuario.builder()
                .id(1L)
                .nome("Usuário Teste")
                .email("teste@teste.com")
                .tipo(TipoUsuario.ALUNO)
                .build();

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));

        // Act
        UsuarioResponse resultado = usuarioService.buscarUsuarioPorId(1L);

        // Assert
        assertNotNull(resultado);
        assertEquals(1L, resultado.getId());
        assertEquals("Usuário Teste", resultado.getNome());
        assertEquals("teste@teste.com", resultado.getEmail());
        assertEquals("ALUNO", resultado.getTipo());
        verify(usuarioRepository).findById(1L);
    }

    @Test
    @DisplayName("Deve lançar exceção ao buscar usuário inexistente")
    void deveLancarExcecaoAoBuscarUsuarioInexistente() {
        // Arrange
        when(usuarioRepository.findById(999L)).thenReturn(Optional.empty());

        // Act & Assert
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            usuarioService.buscarUsuarioPorId(999L);
        });

        assertEquals("Usuário não encontrado", exception.getMessage());
        verify(usuarioRepository).findById(999L);
    }

    @Test
    @DisplayName("Deve buscar usuário por nome com sucesso")
    void deveBuscarUsuarioPorNomeComSucesso() {
        // Arrange
        Usuario usuario = Usuario.builder()
                .id(1L)
                .nome("Usuário Teste")
                .email("teste@teste.com")
                .tipo(TipoUsuario.ALUNO)
                .build();

        when(usuarioRepository.findByNome("Usuário Teste")).thenReturn(Optional.of(usuario));

        // Act
        UsuarioResponse resultado = usuarioService.buscarUsuarioPorNome("Usuário Teste");

        // Assert
        assertNotNull(resultado);
        assertEquals("Usuário Teste", resultado.getNome());
        verify(usuarioRepository).findByNome("Usuário Teste");
    }

    @Test
    @DisplayName("Deve lançar exceção ao buscar usuário por nome inexistente")
    void deveLancarExcecaoAoBuscarUsuarioPorNomeInexistente() {
        // Arrange
        when(usuarioRepository.findByNome("Inexistente")).thenReturn(Optional.empty());

        // Act & Assert
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            usuarioService.buscarUsuarioPorNome("Inexistente");
        });

        assertEquals("Usuário não encontrado", exception.getMessage());
        verify(usuarioRepository).findByNome("Inexistente");
    }

    @Test
    @DisplayName("Deve listar todos os usuários")
    void deveListarTodosOsUsuarios() {
        // Arrange
        Usuario usuario1 = Usuario.builder()
                .id(1L)
                .nome("Usuário 1")
                .email("usuario1@teste.com")
                .tipo(TipoUsuario.ALUNO)
                .build();

        Usuario usuario2 = Usuario.builder()
                .id(2L)
                .nome("Usuário 2")
                .email("usuario2@teste.com")
                .tipo(TipoUsuario.PROFESSOR)
                .build();

        when(usuarioRepository.findAll()).thenReturn(Arrays.asList(usuario1, usuario2));

        // Act
        List<UsuarioResponse> resultado = usuarioService.listarUsuarios();

        // Assert
        assertNotNull(resultado);
        assertEquals(2, resultado.size());
        assertEquals("Usuário 1", resultado.get(0).getNome());
        assertEquals("Usuário 2", resultado.get(1).getNome());
        verify(usuarioRepository).findAll();
    }

    @Test
    @DisplayName("Deve atualizar usuário com sucesso")
    void deveAtualizarUsuarioComSucesso() {
        // Arrange
        Usuario usuarioExistente = Usuario.builder()
                .id(1L)
                .nome("Nome Original")
                .email("original@teste.com")
                .password("senha123")
                .tipo(TipoUsuario.ALUNO)
                .build();

        UsuarioRequest dtoAtualizado = new UsuarioRequest();
        dtoAtualizado.setNome("Nome Atualizado");
        dtoAtualizado.setEmail("atualizado@teste.com");

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuarioExistente));
        when(usuarioRepository.saveAndFlush(any(Usuario.class))).thenReturn(usuarioExistente);

        // Act
        assertDoesNotThrow(() -> {
            usuarioService.atualizarUsuarioPorId(1L, dtoAtualizado);
        });

        // Assert
        verify(usuarioRepository).findById(1L);
        verify(usuarioRepository).saveAndFlush(argThat(usuario ->
                usuario.getNome().equals("Nome Atualizado") &&
                usuario.getEmail().equals("atualizado@teste.com")
        ));
    }

    @Test
    @DisplayName("Deve manter valores originais quando campos não forem informados na atualização")
    void deveManterValoresOriginaisQuandoCamposNaoForemInformados() {
        // Arrange
        Usuario usuarioExistente = Usuario.builder()
                .id(1L)
                .nome("Nome Original")
                .email("original@teste.com")
                .password("senha123")
                .tipo(TipoUsuario.ALUNO)
                .build();

        UsuarioRequest dtoAtualizado = new UsuarioRequest();
        dtoAtualizado.setNome(null);
        dtoAtualizado.setEmail(null);

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuarioExistente));
        when(usuarioRepository.saveAndFlush(any(Usuario.class))).thenReturn(usuarioExistente);

        // Act
        assertDoesNotThrow(() -> {
            usuarioService.atualizarUsuarioPorId(1L, dtoAtualizado);
        });

        // Assert
        verify(usuarioRepository).saveAndFlush(argThat(usuario ->
                usuario.getNome().equals("Nome Original") &&
                usuario.getEmail().equals("original@teste.com")
        ));
    }

    @Test
    @DisplayName("Deve lançar exceção ao atualizar usuário inexistente")
    void deveLancarExcecaoAoAtualizarUsuarioInexistente() {
        // Arrange
        UsuarioRequest dto = new UsuarioRequest();
        when(usuarioRepository.findById(999L)).thenReturn(Optional.empty());

        // Act & Assert
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            usuarioService.atualizarUsuarioPorId(999L, dto);
        });

        assertEquals("Usuário não encontrado", exception.getMessage());
        verify(usuarioRepository).findById(999L);
        verify(usuarioRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Deve deletar usuário com sucesso")
    void deveDeletarUsuarioComSucesso() {
        // Arrange
        Usuario usuario = Usuario.builder()
                .id(1L)
                .nome("Usuário Teste")
                .build();

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        doNothing().when(usuarioRepository).delete(usuario);

        // Act
        assertDoesNotThrow(() -> {
            usuarioService.deletarUsuarioPorId(1L);
        });

        // Assert
        verify(usuarioRepository).findById(1L);
        verify(usuarioRepository).delete(usuario);
    }

    @Test
    @DisplayName("Deve lançar exceção ao deletar usuário inexistente")
    void deveLancarExcecaoAoDeletarUsuarioInexistente() {
        // Arrange
        when(usuarioRepository.findById(999L)).thenReturn(Optional.empty());

        // Act & Assert
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            usuarioService.deletarUsuarioPorId(999L);
        });

        assertEquals("Usuário com ID 999 não encontrado.", exception.getMessage());
        verify(usuarioRepository).findById(999L);
        verify(usuarioRepository, never()).delete(any());
    }
}

