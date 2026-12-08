package br.com.projetosorteio.backend;

import br.com.projetosorteio.backend.repository.SorteioRepository;
import br.com.projetosorteio.backend.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testes de integração: sobem o Spring Boot inteiro numa porta aleatória e conversam com ele
 * por HTTP, usando um MySQL de verdade (no GitHub Actions, um container de serviço).
 * A conexão vem das variáveis DB_URL, DB_USER e DB_PASSWORD.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SorteioApiIT {

    @Value("${local.server.port}")
    private int porta;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private SorteioRepository sorteioRepository;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    @DisplayName("1. Cadastro e login criam uma sessão autenticada que permite criar um sorteio")
    void cadastroELoginPermitemCriarSessao() throws Exception {
        String email = emailUnico();

        HttpResponse<String> cadastro = enviar("POST", "/api/auth/cadastro", credenciais(email, "segredo123"), null);
        assertEquals(201, cadastro.statusCode());
        assertTrue(usuarioRepository.findByEmail(email).isPresent(), "usuário deveria estar gravado no banco");

        String cookie = login(email, "segredo123");

        HttpResponse<String> criada = enviar("POST", "/api/sessoes", "{\"numeroMinimo\":1,\"numeroMaximo\":10}", cookie);
        assertEquals(201, criada.statusCode());
        assertEquals(10, numero(criada.body(), "totalPossiveis"));
        assertEquals(0, numero(criada.body(), "totalSorteados"));

        long idSessao = numero(criada.body(), "idSessao");
        HttpResponse<String> consulta = enviar("GET", "/api/sessoes/" + idSessao, null, cookie);
        assertEquals(200, consulta.statusCode());
    }

    @Test
    @DisplayName("2. Sorteia todos os números do intervalo sem repetir e grava no banco")
    void sorteiaTodosOsNumerosSemRepetir() throws Exception {
        String cookie = cadastrarELogar();
        HttpResponse<String> criada = enviar("POST", "/api/sessoes", "{\"numeroMinimo\":1,\"numeroMaximo\":5}", cookie);
        long idSessao = numero(criada.body(), "idSessao");

        Set<Long> sorteados = new HashSet<>();
        for (int i = 0; i < 5; i++) {
            HttpResponse<String> sorteio = enviar("POST", "/api/sessoes/" + idSessao + "/sortear", "{}", cookie);
            assertEquals(201, sorteio.statusCode());
            long numero = numero(sorteio.body(), "numeroSorteado");
            assertTrue(numero >= 1 && numero <= 5, "número fora do intervalo: " + numero);
            assertTrue(sorteados.add(numero), "número repetido: " + numero);
        }

        HttpResponse<String> esgotado = enviar("POST", "/api/sessoes/" + idSessao + "/sortear", "{}", cookie);
        assertEquals(400, esgotado.statusCode());
        assertTrue(esgotado.body().contains("Todos os números deste intervalo já foram sorteados"));
        assertEquals(5, sorteioRepository.findByIdSessaoOrderByIdSorteioAsc(idSessao).size());

        HttpResponse<String> reset = enviar("DELETE", "/api/sessoes/" + idSessao + "/sorteios", null, cookie);
        assertEquals(204, reset.statusCode());
        assertEquals(0, sorteioRepository.findByIdSessaoOrderByIdSorteioAsc(idSessao).size());
    }

    @Test
    @DisplayName("3. A API bloqueia acesso sem login, e-mail repetido, senha errada e sessão de outro usuário")
    void regrasDeAcessoSaoRespeitadas() throws Exception {
        HttpResponse<String> semLogin = enviar("POST", "/api/sessoes", "{\"numeroMinimo\":1,\"numeroMaximo\":10}", null);
        assertEquals(401, semLogin.statusCode());

        String email = emailUnico();
        assertEquals(201, enviar("POST", "/api/auth/cadastro", credenciais(email, "segredo123"), null).statusCode());
        assertEquals(409, enviar("POST", "/api/auth/cadastro", credenciais(email, "outra123"), null).statusCode());
        assertEquals(401, enviar("POST", "/api/auth/login", credenciais(email, "errada123"), null).statusCode());

        String cookieDono = login(email, "segredo123");
        HttpResponse<String> criada = enviar("POST", "/api/sessoes", "{\"numeroMinimo\":1,\"numeroMaximo\":10}", cookieDono);
        long idSessao = numero(criada.body(), "idSessao");

        String cookieOutro = cadastrarELogar();
        HttpResponse<String> intruso = enviar("POST", "/api/sessoes/" + idSessao + "/sortear", "{}", cookieOutro);
        assertEquals(400, intruso.statusCode());
        assertTrue(intruso.body().contains("Sessão não encontrada"));
    }

    // ---------------------------------------------------------------- utilitários

    private String cadastrarELogar() throws Exception {
        String email = emailUnico();
        assertEquals(201, enviar("POST", "/api/auth/cadastro", credenciais(email, "segredo123"), null).statusCode());
        return login(email, "segredo123");
    }

    /** Faz login e devolve o cookie de sessão (JSESSIONID) que o Spring Boot criou. */
    private String login(String email, String senha) throws Exception {
        HttpResponse<String> resposta = enviar("POST", "/api/auth/login", credenciais(email, senha), null);
        assertEquals(200, resposta.statusCode());
        String setCookie = resposta.headers().firstValue("Set-Cookie").orElse(null);
        assertNotNull(setCookie, "o login deveria devolver o cookie de sessão");
        assertTrue(setCookie.startsWith("JSESSIONID="), "cookie inesperado: " + setCookie);
        return setCookie.split(";", 2)[0];
    }

    private HttpResponse<String> enviar(String metodo, String caminho, String json, String cookie)
            throws IOException, InterruptedException {
        HttpRequest.Builder requisicao = HttpRequest.newBuilder(URI.create("http://localhost:" + porta + caminho))
                .header("Content-Type", "application/json")
                .method(metodo, json == null
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(json));
        if (cookie != null) {
            requisicao.header("Cookie", cookie);
        }
        return http.send(requisicao.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static String credenciais(String email, String senha) {
        return "{\"email\":\"" + email + "\",\"senha\":\"" + senha + "\"}";
    }

    private static String emailUnico() {
        return "it-" + UUID.randomUUID() + "@teste.com";
    }

    private static long numero(String json, String campo) {
        Matcher m = Pattern.compile("\"" + campo + "\"\\s*:\\s*(-?\\d+)").matcher(json);
        assertTrue(m.find(), "campo " + campo + " não encontrado em: " + json);
        return Long.parseLong(m.group(1));
    }
}
