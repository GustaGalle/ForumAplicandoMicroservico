package com.ifsp.forum.business;

import com.ifsp.forum.dto.AlgoritmoRequestDTO;
import com.ifsp.forum.dto.AlgoritmoResponseDTO;
import com.ifsp.forum.entidys.Algoritmo;
import com.ifsp.forum.repository.AlgoritmoRepository;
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
@DisplayName("Testes do AlgoritmoService - Regras de Negócio")
class AlgoritmoServiceTest {

    @Mock
    private AlgoritmoRepository algoritmoRepository;

    @InjectMocks
    private AlgoritmoService algoritmoService;

    private AlgoritmoRequestDTO algoritmoRequestDTO;

    @BeforeEach
    void setUp() {
        algoritmoRequestDTO = new AlgoritmoRequestDTO();
        algoritmoRequestDTO.setTitulo("Soma de Dois Números");
        algoritmoRequestDTO.setDescricao("Some dois números inteiros");
        algoritmoRequestDTO.setLinguagemPermitida("java");
        algoritmoRequestDTO.setGabarito("public class Solution { public int soma(int a, int b) { return a + b; } }");
        algoritmoRequestDTO.setJudge0LanguageId(62); // Java
        algoritmoRequestDTO.setCasosDeTeste("[{\"entrada\":\"1 2\",\"saidaEsperada\":\"3\"}]");
    }

    @Test
    @DisplayName("Deve criar algoritmo com sucesso")
    void deveCriarAlgoritmoComSucesso() {
        when(algoritmoRepository.save(any(Algoritmo.class))).thenAnswer(invocation -> {
            Algoritmo algoritmo = invocation.getArgument(0);
            algoritmo.setId(1L);
            return algoritmo;
        });

        AlgoritmoResponseDTO resultado = algoritmoService.criarAlgoritmo(algoritmoRequestDTO);

        assertNotNull(resultado);
        assertEquals("Soma de Dois Números", resultado.getTitulo());
        assertEquals("Some dois números inteiros", resultado.getDescricao());
        assertEquals("java", resultado.getLinguagemPermitida());
        assertEquals(62, resultado.getJudge0LanguageId());
        verify(algoritmoRepository).save(any(Algoritmo.class));
    }

    @Test
    @DisplayName("Deve buscar algoritmo por ID com sucesso")
    void deveBuscarAlgoritmoPorIdComSucesso() {
        Algoritmo algoritmo = Algoritmo.builder()
                .id(1L)
                .titulo("Soma de Dois Números")
                .descricao("Some dois números inteiros")
                .linguagemPermitida("java")
                .judge0LanguageId(62)
                .build();

        when(algoritmoRepository.findById(1L)).thenReturn(Optional.of(algoritmo));

        AlgoritmoResponseDTO resultado = algoritmoService.buscarPorId(1L);

        assertNotNull(resultado);
        assertEquals(1L, resultado.getId());
        assertEquals("Soma de Dois Números", resultado.getTitulo());
        verify(algoritmoRepository).findById(1L);
    }

    @Test
    @DisplayName("Deve lançar exceção ao buscar algoritmo inexistente")
    void deveLancarExcecaoAoBuscarAlgoritmoInexistente() {
        when(algoritmoRepository.findById(999L)).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            algoritmoService.buscarPorId(999L);
        });

        assertEquals("Algoritmo não encontrado", exception.getMessage());
        verify(algoritmoRepository).findById(999L);
    }

    @Test
    @DisplayName("Deve listar todos os algoritmos")
    void deveListarTodosOsAlgoritmos() {
        Algoritmo algoritmo1 = Algoritmo.builder()
                .id(1L)
                .titulo("Soma de Dois Números")
                .build();

        Algoritmo algoritmo2 = Algoritmo.builder()
                .id(2L)
                .titulo("Multiplicação")
                .build();

        when(algoritmoRepository.findAll()).thenReturn(Arrays.asList(algoritmo1, algoritmo2));

        List<AlgoritmoResponseDTO> resultado = algoritmoService.listarTodos();

        assertNotNull(resultado);
        assertEquals(2, resultado.size());
        assertEquals("Soma de Dois Números", resultado.get(0).getTitulo());
        assertEquals("Multiplicação", resultado.get(1).getTitulo());
        verify(algoritmoRepository).findAll();
    }

    @Test
    @DisplayName("Deve atualizar algoritmo com sucesso")
    void deveAtualizarAlgoritmoComSucesso() {
        Algoritmo algoritmoExistente = Algoritmo.builder()
                .id(1L)
                .titulo("Título Original")
                .descricao("Descrição Original")
                .linguagemPermitida("java")
                .judge0LanguageId(62)
                .build();

        AlgoritmoRequestDTO dtoAtualizado = new AlgoritmoRequestDTO();
        dtoAtualizado.setTitulo("Título Atualizado");
        dtoAtualizado.setDescricao("Descrição Atualizada");

        when(algoritmoRepository.findById(1L)).thenReturn(Optional.of(algoritmoExistente));
        when(algoritmoRepository.save(any(Algoritmo.class))).thenReturn(algoritmoExistente);

        // Act
        AlgoritmoResponseDTO resultado = algoritmoService.atualizarAlgoritmo(1L, dtoAtualizado);

        // Assert
        assertNotNull(resultado);
        verify(algoritmoRepository).findById(1L);
        verify(algoritmoRepository).save(argThat(algoritmo ->
                algoritmo.getTitulo().equals("Título Atualizado") &&
                algoritmo.getDescricao().equals("Descrição Atualizada")
        ));
    }

    @Test
    @DisplayName("Deve manter valores originais quando campos não forem informados na atualização")
    void deveManterValoresOriginaisQuandoCamposNaoForemInformados() {
        // Arrange
        Algoritmo algoritmoExistente = Algoritmo.builder()
                .id(1L)
                .titulo("Título Original")
                .descricao("Descrição Original")
                .linguagemPermitida("java")
                .judge0LanguageId(62)
                .build();

        AlgoritmoRequestDTO dtoAtualizado = new AlgoritmoRequestDTO();
        dtoAtualizado.setTitulo(null);
        dtoAtualizado.setDescricao(null);

        when(algoritmoRepository.findById(1L)).thenReturn(Optional.of(algoritmoExistente));
        when(algoritmoRepository.save(any(Algoritmo.class))).thenReturn(algoritmoExistente);

        // Act
        algoritmoService.atualizarAlgoritmo(1L, dtoAtualizado);

        // Assert
        verify(algoritmoRepository).save(argThat(algoritmo ->
                algoritmo.getTitulo().equals("Título Original") &&
                algoritmo.getDescricao().equals("Descrição Original")
        ));
    }

    @Test
    @DisplayName("Deve lançar exceção ao atualizar algoritmo inexistente")
    void deveLancarExcecaoAoAtualizarAlgoritmoInexistente() {
        // Arrange
        AlgoritmoRequestDTO dto = new AlgoritmoRequestDTO();
        when(algoritmoRepository.findById(999L)).thenReturn(Optional.empty());

        // Act & Assert
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            algoritmoService.atualizarAlgoritmo(999L, dto);
        });

        assertEquals("Algoritmo não encontrado", exception.getMessage());
        verify(algoritmoRepository).findById(999L);
        verify(algoritmoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve deletar algoritmo com sucesso")
    void deveDeletarAlgoritmoComSucesso() {
        // Arrange
        when(algoritmoRepository.existsById(1L)).thenReturn(true);
        doNothing().when(algoritmoRepository).deleteById(1L);

        // Act
        assertDoesNotThrow(() -> {
            algoritmoService.deletarAlgoritmo(1L);
        });

        // Assert
        verify(algoritmoRepository).existsById(1L);
        verify(algoritmoRepository).deleteById(1L);
    }

    @Test
    @DisplayName("Deve lançar exceção ao deletar algoritmo inexistente")
    void deveLancarExcecaoAoDeletarAlgoritmoInexistente() {
        // Arrange
        when(algoritmoRepository.existsById(999L)).thenReturn(false);

        // Act & Assert
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            algoritmoService.deletarAlgoritmo(999L);
        });

        assertEquals("Algoritmo não encontrado", exception.getMessage());
        verify(algoritmoRepository).existsById(999L);
        verify(algoritmoRepository, never()).deleteById(any());
    }
}

