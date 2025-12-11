package com.ifsp.forum.business;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ifsp.forum.config.Judge0Config;
import com.ifsp.forum.dto.SubmissaoResponseDTO;
import com.ifsp.forum.entidys.Algoritmo;
import com.ifsp.forum.entidys.Submissao;
import com.ifsp.forum.entidys.TipoUsuario;
import com.ifsp.forum.entidys.Usuario;
import com.ifsp.forum.repository.SubmissaoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Testes do Judge0Service - Regras de Negócio")
class Judge0ServiceTest {

    @Mock
    private SubmissaoRepository submissaoRepository;

    @Mock
    private Judge0Config judge0Config;

    @Mock
    private RestTemplate restTemplate;

    @InjectMocks
    private Judge0Service judge0Service;

    private Submissao submissao;
    private Algoritmo algoritmo;
    private Usuario usuario;

    @BeforeEach
    void setUp() {
        // Injetar ObjectMapper manualmente
        ReflectionTestUtils.setField(judge0Service, "objectMapper", new ObjectMapper());

        usuario = Usuario.builder()
                .id(1L)
                .nome("Usuário Teste")
                .email("usuario@teste.com")
                .tipo(TipoUsuario.ALUNO)
                .build();

        algoritmo = Algoritmo.builder()
                .id(1L)
                .titulo("Soma de Dois Números")
                .judge0LanguageId(62) // Java
                .casosDeTeste("[{\"entrada\":\"1 2\",\"saidaEsperada\":\"3\"}]")
                .build();

        submissao = Submissao.builder()
                .id(1L)
                .usuario(usuario)
                .algoritmo(algoritmo)
                .codigo("public class Solution { public static void main(String[] args) { System.out.println(3); } }")
                .aprovado(null)
                .feedback(null)
                .build();
        lenient().when(judge0Config.getApiKey()).thenReturn("test-api-key");
        lenient().when(judge0Config.getApiHost()).thenReturn("judge0-test.com");
        lenient().when(judge0Config.getApiUrl()).thenReturn("https://judge0-test.com/submissions");
    }

    @Test
    @DisplayName("Deve lançar exceção quando submissão não for encontrada")
    void deveLancarExcecaoQuandoSubmissaoNaoForEncontrada() {
        when(submissaoRepository.findById(999L)).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            judge0Service.avaliarSubmissao(999L);
        });

        assertEquals("Submissão não encontrada", exception.getMessage());
        verify(submissaoRepository).findById(999L);
        verify(restTemplate, never()).postForEntity(anyString(), any(), any());
    }

    @Test
    @DisplayName("Deve lançar exceção quando código da submissão estiver vazio")
    void deveLancarExcecaoQuandoCodigoEstiverVazio() {
        submissao.setCodigo(null);
        when(submissaoRepository.findById(1L)).thenReturn(Optional.of(submissao));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            judge0Service.avaliarSubmissao(1L);
        });

        assertEquals("Código da submissão está vazio", exception.getMessage());
        verify(submissaoRepository).findById(1L);
        verify(restTemplate, never()).postForEntity(anyString(), any(), any());
    }

    @Test
    @DisplayName("Deve lançar exceção quando código da submissão estiver em branco")
    void deveLancarExcecaoQuandoCodigoEstiverEmBranco() {
        submissao.setCodigo("   ");
        when(submissaoRepository.findById(1L)).thenReturn(Optional.of(submissao));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            judge0Service.avaliarSubmissao(1L);
        });

        assertEquals("Código da submissão está vazio", exception.getMessage());
        verify(submissaoRepository).findById(1L);
    }

    @Test
    @DisplayName("Deve lançar exceção quando algoritmo não possuir Judge0 language ID")
    void deveLancarExcecaoQuandoAlgoritmoNaoPossuirLanguageId() {
        algoritmo.setJudge0LanguageId(null);
        when(submissaoRepository.findById(1L)).thenReturn(Optional.of(submissao));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            judge0Service.avaliarSubmissao(1L);
        });

        assertEquals("O algoritmo não possui um Judge0 language ID definido", exception.getMessage());
        verify(submissaoRepository).findById(1L);
    }

    @Test
    @DisplayName("Deve lançar exceção quando algoritmo não possuir casos de teste")
    void deveLancarExcecaoQuandoAlgoritmoNaoPossuirCasosDeTeste() {
        algoritmo.setCasosDeTeste(null);
        when(submissaoRepository.findById(1L)).thenReturn(Optional.of(submissao));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            judge0Service.avaliarSubmissao(1L);
        });

        assertEquals("O algoritmo não possui casos de teste definidos", exception.getMessage());
        verify(submissaoRepository).findById(1L);
    }

    @Test
    @DisplayName("Deve lançar exceção quando casos de teste estiverem vazios")
    void deveLancarExcecaoQuandoCasosDeTesteEstiveremVazios() {
        algoritmo.setCasosDeTeste("   ");
        when(submissaoRepository.findById(1L)).thenReturn(Optional.of(submissao));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            judge0Service.avaliarSubmissao(1L);
        });

        assertEquals("O algoritmo não possui casos de teste definidos", exception.getMessage());
        verify(submissaoRepository).findById(1L);
    }

    @Test
    @DisplayName("Deve lançar exceção quando resposta do Judge0 for nula")
    void deveLancarExcecaoQuandoRespostaDoJudge0ForNula() {
        when(submissaoRepository.findById(1L)).thenReturn(Optional.of(submissao));
        when(restTemplate.postForEntity(anyString(), any(), eq(Map.class)))
                .thenReturn(new ResponseEntity<>(null, HttpStatus.OK));
        when(submissaoRepository.save(any(Submissao.class))).thenReturn(submissao);

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            judge0Service.avaliarSubmissao(1L);
        });

        assertTrue(exception.getMessage().contains("Erro ao avaliar submissão"));
        verify(submissaoRepository).findById(1L);
        verify(restTemplate).postForEntity(anyString(), any(), eq(Map.class));
    }

    @Test
    @DisplayName("Deve aprovar submissão quando todos os casos de teste passarem")
    void deveAprovarSubmissaoQuandoTodosOsCasosPassarem() {
        Map<String, Object> responseBody = new HashMap<>();
        responseBody.put("status", 3); // Accepted
        responseBody.put("stdout", "3");
        responseBody.put("compile_output", "");
        responseBody.put("stderr", "");

        ResponseEntity<Map> responseEntity = new ResponseEntity<>((Map) responseBody, HttpStatus.OK);

        when(submissaoRepository.findById(1L)).thenReturn(Optional.of(submissao));
        when(restTemplate.postForEntity(anyString(), any(), eq(Map.class))).thenReturn(responseEntity);
        when(submissaoRepository.save(any(Submissao.class))).thenReturn(submissao);

        SubmissaoResponseDTO resultado = judge0Service.avaliarSubmissao(1L);

        assertNotNull(resultado);
        assertTrue(resultado.getAprovado());
        assertNotNull(resultado.getFeedback());
        verify(submissaoRepository).save(argThat(submissao ->
                submissao.getAprovado() == true
        ));
    }

    @Test
    @DisplayName("Deve reprovar submissão quando houver erro de compilação")
    void deveReprovarSubmissaoQuandoHouverErroDeCompilacao() {
        Map<String, Object> responseBody = new HashMap<>();
        responseBody.put("status", 6); // Compilation Error
        responseBody.put("stdout", "");
        responseBody.put("compile_output", "Erro de compilação");
        responseBody.put("stderr", "");

        ResponseEntity<Map> responseEntity = new ResponseEntity<>((Map) responseBody, HttpStatus.OK);

        when(submissaoRepository.findById(1L)).thenReturn(Optional.of(submissao));
        when(restTemplate.postForEntity(anyString(), any(), eq(Map.class))).thenReturn(responseEntity);
        when(submissaoRepository.save(any(Submissao.class))).thenReturn(submissao);

        SubmissaoResponseDTO resultado = judge0Service.avaliarSubmissao(1L);

        assertNotNull(resultado);
        assertFalse(resultado.getAprovado());
        assertTrue(resultado.getFeedback().contains("Erro de Compilação"));
        verify(submissaoRepository).save(argThat(submissao ->
                submissao.getAprovado() == false
        ));
    }

    @Test
    @DisplayName("Deve reprovar submissão quando houver erro de runtime")
    void deveReprovarSubmissaoQuandoHouverErroDeRuntime() {
        Map<String, Object> responseBody = new HashMap<>();
        responseBody.put("status", 7); // Runtime Error
        responseBody.put("stdout", "");
        responseBody.put("compile_output", "");
        responseBody.put("stderr", "NullPointerException");

        ResponseEntity<Map> responseEntity = new ResponseEntity<>((Map) responseBody, HttpStatus.OK);

        when(submissaoRepository.findById(1L)).thenReturn(Optional.of(submissao));
        when(restTemplate.postForEntity(anyString(), any(), eq(Map.class))).thenReturn(responseEntity);
        when(submissaoRepository.save(any(Submissao.class))).thenReturn(submissao);

        SubmissaoResponseDTO resultado = judge0Service.avaliarSubmissao(1L);

        assertNotNull(resultado);
        assertFalse(resultado.getAprovado());
        assertTrue(resultado.getFeedback().contains("Erro de Runtime"));
        verify(submissaoRepository).save(argThat(submissao ->
                submissao.getAprovado() == false
        ));
    }

    @Test
    @DisplayName("Deve reprovar submissão quando saída não corresponder ao esperado")
    void deveReprovarSubmissaoQuandoSaidaNaoCorresponder() {
        Map<String, Object> responseBody = new HashMap<>();
        responseBody.put("status", 3); // Accepted
        responseBody.put("stdout", "5"); // Saída errada (esperado 3)
        responseBody.put("compile_output", "");
        responseBody.put("stderr", "");

        ResponseEntity<Map> responseEntity = new ResponseEntity<>((Map) responseBody, HttpStatus.OK);

        when(submissaoRepository.findById(1L)).thenReturn(Optional.of(submissao));
        when(restTemplate.postForEntity(anyString(), any(), eq(Map.class))).thenReturn(responseEntity);
        when(submissaoRepository.save(any(Submissao.class))).thenReturn(submissao);

        SubmissaoResponseDTO resultado = judge0Service.avaliarSubmissao(1L);

        assertNotNull(resultado);
        assertFalse(resultado.getAprovado());
        assertTrue(resultado.getFeedback().contains("Falhou"));
        verify(submissaoRepository).save(argThat(submissao ->
                submissao.getAprovado() == false
        ));
    }

    @Test
    @DisplayName("Deve tratar exceção ao processar casos de teste inválidos")
    void deveTratarExcecaoAoProcessarCasosDeTesteInvalidos() {
        algoritmo.setCasosDeTeste("JSON inválido");
        when(submissaoRepository.findById(1L)).thenReturn(Optional.of(submissao));
        when(submissaoRepository.save(any(Submissao.class))).thenReturn(submissao);

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            judge0Service.avaliarSubmissao(1L);
        });

        assertTrue(exception.getMessage().contains("Erro ao avaliar submissão"));
        verify(submissaoRepository).save(argThat(submissao ->
                submissao.getAprovado() == false &&
                        submissao.getFeedback().contains("Erro ao avaliar submissão no Judge0")
        ));
    }
}