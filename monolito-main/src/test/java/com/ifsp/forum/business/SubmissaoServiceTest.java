package com.ifsp.forum.business;

import com.ifsp.forum.dto.SubmissaoDTO;
import com.ifsp.forum.dto.SubmissaoResponseDTO;
import com.ifsp.forum.entidys.Algoritmo;
import com.ifsp.forum.entidys.Submissao;
import com.ifsp.forum.entidys.Usuario;
import com.ifsp.forum.entidys.TipoUsuario;
import com.ifsp.forum.repository.AlgoritmoRepository;
import com.ifsp.forum.repository.SubmissaoRepository;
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
@DisplayName("Testes do SubmissaoService - Regras de Negócio")
class SubmissaoServiceTest {

    @Mock
    private SubmissaoRepository submissaoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private AlgoritmoRepository algoritmoRepository;

    @Mock
    private Judge0Service judge0Service;

    @InjectMocks
    private SubmissaoService submissaoService;

    private SubmissaoDTO submissaoDTO;
    private Usuario usuario;
    private Algoritmo algoritmo;

    @BeforeEach
    void setUp() {
        submissaoDTO = new SubmissaoDTO();
        submissaoDTO.setUsuarioId(1L);
        submissaoDTO.setAlgoritmoId(1L);
        submissaoDTO.setCodigo("public class Solution { public int soma(int a, int b) { return a + b; } }");

        usuario = Usuario.builder()
                .id(1L)
                .nome("Usuário Teste")
                .email("usuario@teste.com")
                .tipo(TipoUsuario.ALUNO)
                .build();

        algoritmo = Algoritmo.builder()
                .id(1L)
                .titulo("Soma de Dois Números")
                .descricao("Some dois números")
                .judge0LanguageId(62)
                .casosDeTeste("[{\"entrada\":\"1 2\",\"saidaEsperada\":\"3\"}]")
                .build();
    }

    @Test
    @DisplayName("Deve lançar exceção quando usuário não for encontrado")
    void deveLancarExcecaoQuandoUsuarioNaoForEncontrado() {
        // Arrange
        when(usuarioRepository.findById(1L)).thenReturn(Optional.empty());

        // Act & Assert
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            submissaoService.criarSubmissao(submissaoDTO);
        });

        assertEquals("Usuário não encontrado", exception.getMessage());
        verify(usuarioRepository).findById(1L);
        verify(algoritmoRepository, never()).findById(any());
        verify(submissaoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve lançar exceção quando algoritmo não for encontrado")
    void deveLancarExcecaoQuandoAlgoritmoNaoForEncontrado() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        when(algoritmoRepository.findById(1L)).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            submissaoService.criarSubmissao(submissaoDTO);
        });

        assertEquals("Algoritmo não encontrado", exception.getMessage());
        verify(usuarioRepository).findById(1L);
        verify(algoritmoRepository).findById(1L);
        verify(submissaoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve criar submissão e avaliar com sucesso")
    void deveCriarSubmissaoEAvaliarComSucesso() {
        Submissao submissaoSalva = Submissao.builder()
                .id(1L)
                .usuario(usuario)
                .algoritmo(algoritmo)
                .codigo(submissaoDTO.getCodigo())
                .aprovado(true)
                .feedback("Aprovado")
                .build();

        SubmissaoResponseDTO responseDTO = SubmissaoResponseDTO.builder()
                .id(1L)
                .usuarioId(1L)
                .algoritmoId(1L)
                .codigo(submissaoDTO.getCodigo())
                .aprovado(true)
                .feedback("Aprovado")
                .build();

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        when(algoritmoRepository.findById(1L)).thenReturn(Optional.of(algoritmo));
        when(submissaoRepository.save(any(Submissao.class))).thenReturn(submissaoSalva);
        when(judge0Service.avaliarSubmissao(1L)).thenReturn(responseDTO);

        SubmissaoResponseDTO resultado = submissaoService.criarSubmissao(submissaoDTO);

        assertNotNull(resultado);
        assertEquals(1L, resultado.getId());
        assertTrue(resultado.getAprovado());
        verify(usuarioRepository).findById(1L);
        verify(algoritmoRepository).findById(1L);
        verify(submissaoRepository).save(argThat(submissao ->
                submissao.getCodigo().equals(submissaoDTO.getCodigo()) &&
                submissao.getUsuario().getId().equals(1L) &&
                submissao.getAlgoritmo().getId().equals(1L) &&
                submissao.getAprovado() == null // Inicialmente null
        ));
        verify(judge0Service).avaliarSubmissao(1L);
    }

    @Test
    @DisplayName("Deve tratar erro na avaliação do Judge0 e retornar submissão com erro")
    void deveTratarErroNaAvaliacaoDoJudge0() {
        Submissao submissaoSalva = Submissao.builder()
                .id(1L)
                .usuario(usuario)
                .algoritmo(algoritmo)
                .codigo(submissaoDTO.getCodigo())
                .aprovado(null)
                .feedback(null)
                .build();

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        when(algoritmoRepository.findById(1L)).thenReturn(Optional.of(algoritmo));
        when(submissaoRepository.save(any(Submissao.class))).thenReturn(submissaoSalva);
        when(judge0Service.avaliarSubmissao(1L))
                .thenThrow(new RuntimeException("Erro ao avaliar"));

        SubmissaoResponseDTO resultado = submissaoService.criarSubmissao(submissaoDTO);

        assertNotNull(resultado);
        assertFalse(resultado.getAprovado());
        assertTrue(resultado.getFeedback().contains("Erro ao avaliar submissão"));
        verify(judge0Service).avaliarSubmissao(1L);
        verify(submissaoRepository, times(2)).save(any()); // Uma vez na criação, outra no tratamento de erro
    }

    @Test
    @DisplayName("Deve listar todas as submissões")
    void deveListarTodasAsSubmissoes() {
        Submissao submissao1 = Submissao.builder()
                .id(1L)
                .usuario(usuario)
                .algoritmo(algoritmo)
                .codigo("código 1")
                .aprovado(true)
                .build();

        Submissao submissao2 = Submissao.builder()
                .id(2L)
                .usuario(usuario)
                .algoritmo(algoritmo)
                .codigo("código 2")
                .aprovado(false)
                .build();

        when(submissaoRepository.findAll()).thenReturn(Arrays.asList(submissao1, submissao2));

        List<SubmissaoResponseDTO> resultado = submissaoService.listarSubmissoes();

        assertNotNull(resultado);
        assertEquals(2, resultado.size());
        verify(submissaoRepository).findAll();
    }

    @Test
    @DisplayName("Deve buscar submissão por ID com sucesso")
    void deveBuscarSubmissaoPorIdComSucesso() {
        Submissao submissao = Submissao.builder()
                .id(1L)
                .usuario(usuario)
                .algoritmo(algoritmo)
                .codigo("código")
                .aprovado(true)
                .feedback("Aprovado")
                .build();

        when(submissaoRepository.findById(1L)).thenReturn(Optional.of(submissao));

        SubmissaoResponseDTO resultado = submissaoService.buscarPorId(1L);

        assertNotNull(resultado);
        assertEquals(1L, resultado.getId());
        assertTrue(resultado.getAprovado());
        verify(submissaoRepository).findById(1L);
    }

    @Test
    @DisplayName("Deve lançar exceção ao buscar submissão inexistente")
    void deveLancarExcecaoAoBuscarSubmissaoInexistente() {
        when(submissaoRepository.findById(999L)).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            submissaoService.buscarPorId(999L);
        });

        assertEquals("Submissão não encontrada", exception.getMessage());
        verify(submissaoRepository).findById(999L);
    }

    @Test
    @DisplayName("Deve listar submissões por usuário")
    void deveListarSubmissoesPorUsuario() {
        Submissao submissao1 = Submissao.builder()
                .id(1L)
                .usuario(usuario)
                .algoritmo(algoritmo)
                .codigo("código 1")
                .build();

        Submissao submissao2 = Submissao.builder()
                .id(2L)
                .usuario(usuario)
                .algoritmo(algoritmo)
                .codigo("código 2")
                .build();

        when(submissaoRepository.findByUsuarioId(1L)).thenReturn(Arrays.asList(submissao1, submissao2));

        List<SubmissaoResponseDTO> resultado = submissaoService.listarPorUsuario(1L);

        assertNotNull(resultado);
        assertEquals(2, resultado.size());
        verify(submissaoRepository).findByUsuarioId(1L);
    }

    @Test
    @DisplayName("Deve listar submissões por algoritmo")
    void deveListarSubmissoesPorAlgoritmo() {
        Submissao submissao1 = Submissao.builder()
                .id(1L)
                .usuario(usuario)
                .algoritmo(algoritmo)
                .codigo("código 1")
                .build();

        Submissao submissao2 = Submissao.builder()
                .id(2L)
                .usuario(usuario)
                .algoritmo(algoritmo)
                .codigo("código 2")
                .build();

        when(submissaoRepository.findByAlgoritmoId(1L)).thenReturn(Arrays.asList(submissao1, submissao2));

        List<SubmissaoResponseDTO> resultado = submissaoService.listarPorAlgoritmo(1L);

        assertNotNull(resultado);
        assertEquals(2, resultado.size());
        verify(submissaoRepository).findByAlgoritmoId(1L);
    }

    @Test
    @DisplayName("Deve deletar submissão com sucesso")
    void deveDeletarSubmissaoComSucesso() {
        when(submissaoRepository.existsById(1L)).thenReturn(true);
        doNothing().when(submissaoRepository).deleteById(1L);

        assertDoesNotThrow(() -> {
            submissaoService.deletarSubmissao(1L);
        });

        verify(submissaoRepository).existsById(1L);
        verify(submissaoRepository).deleteById(1L);
    }

    @Test
    @DisplayName("Deve lançar exceção ao deletar submissão inexistente")
    void deveLancarExcecaoAoDeletarSubmissaoInexistente() {
        when(submissaoRepository.existsById(999L)).thenReturn(false);

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            submissaoService.deletarSubmissao(999L);
        });

        assertEquals("Submissão não encontrada", exception.getMessage());
        verify(submissaoRepository).existsById(999L);
        verify(submissaoRepository, never()).deleteById(any());
    }
}

