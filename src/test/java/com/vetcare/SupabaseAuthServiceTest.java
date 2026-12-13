
package com.vetcare;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.vetcare.exception.AuthenticationException;
import com.vetcare.exception.DataAccessException;
import com.vetcare.service.SupabaseAuthService;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SupabaseAuthServiceTest {

    private static final ObjectMapper MAPPER =
            new ObjectMapper();

    private static final UUID USER_ID = UUID.fromString(
            "550e8400-e29b-41d4-a716-446655440000");

    private HttpServer server;
    private SupabaseAuthService authService;

    private volatile int responseStatus;
    private volatile String responseBody;

    private volatile String requestBody;
    private volatile String requestMethod;
    private volatile String requestQuery;
    private volatile String requestApiKey;

    @BeforeEach
    void setUp() throws IOException {

        responseStatus = 200;

        responseBody = """
                {
                    "user": {
                        "id": "%s"
                    }
                }
                """.formatted(USER_ID);

        server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0);

        server.createContext(
                "/auth/v1/token",
                this::handleRequest);

        server.start();

        String baseUrl = "http://127.0.0.1:"
                + server.getAddress().getPort();

        authService = new SupabaseAuthService(
                HttpClient.newHttpClient(),
                baseUrl,
                "clave-simulada"
        );
    }

    @AfterEach
    void tearDown() {

        if (server != null) {
            server.stop(0);
        }
    }

    private void handleRequest(HttpExchange exchange)
            throws IOException {

        try (exchange) {

            requestMethod = exchange.getRequestMethod();
            requestQuery = exchange.getRequestURI().getQuery();

            requestApiKey = exchange.getRequestHeaders()
                    .getFirst("apikey");

            requestBody = new String(
                    exchange.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8);

            byte[] response = responseBody.getBytes(
                    StandardCharsets.UTF_8);

            exchange.getResponseHeaders().set(
                    "Content-Type", "application/json");

            exchange.sendResponseHeaders(
                    responseStatus, response.length);

            exchange.getResponseBody().write(response);
        }
    }

    @Test
    void debeAutenticarCorrectamente() {

        UUID result = authService.authenticate(
                "demo@example.com",
                "clave-demo");

        assertEquals(USER_ID, result);
        assertEquals("POST", requestMethod);
        assertEquals("grant_type=password", requestQuery);
        assertEquals("clave-simulada", requestApiKey);
    }

    @Test
    void debeProcesarCaracteresEspeciales()
            throws IOException {

        String email = "demo@example.com";
        String password = "Clave\"especial\\123\n\tñ";

        UUID result = authService.authenticate(
                email, password);

        JsonNode json = MAPPER.readTree(requestBody);

        assertEquals(USER_ID, result);
        assertEquals(email, json.path("email").asText());
        assertEquals(password, json.path("password").asText());
    }

    @Test
    void debeRechazarCredencialesIncorrectas() {

        responseStatus = 400;
        responseBody = "{\"error\":\"invalid_credentials\"}";

        assertThrows(
                AuthenticationException.class,
                () -> authService.authenticate(
                        "demo@example.com",
                        "incorrecta"));
    }

    @Test
    void debeRechazarAccesoNoAutorizado() {

        responseStatus = 401;
        responseBody = "{\"error\":\"unauthorized\"}";

        assertThrows(
                AuthenticationException.class,
                () -> authService.authenticate(
                        "demo@example.com",
                        "incorrecta"));
    }

    @Test
    void debeManejarDemasiadasSolicitudes() {

        responseStatus = 429;
        responseBody = "{\"error\":\"rate_limit\"}";

        assertThrows(
                DataAccessException.class,
                () -> authService.authenticate(
                        "demo@example.com",
                        "clave-demo"));
    }

    @Test
    void debeManejarErrorDelServidor() {

        responseStatus = 500;
        responseBody = "{\"error\":\"internal_error\"}";

        assertThrows(
                DataAccessException.class,
                () -> authService.authenticate(
                        "demo@example.com",
                        "clave-demo"));
    }

    @Test
    void debeRechazarJsonInvalido() {

        responseBody = "{json-invalido";

        assertThrows(
                DataAccessException.class,
                () -> authService.authenticate(
                        "demo@example.com",
                        "clave-demo"));
    }

    @Test
    void debeRechazarRespuestaSinUsuario() {

        responseBody = """
                {
                    "id": "%s"
                }
                """.formatted(USER_ID);

        assertThrows(
                DataAccessException.class,
                () -> authService.authenticate(
                        "demo@example.com",
                        "clave-demo"));
    }

    @Test
    void debeRechazarUuidInvalido() {

        responseBody = """
                {
                    "user": {
                        "id": "uuid-invalido"
                    }
                }
                """;

        assertThrows(
                DataAccessException.class,
                () -> authService.authenticate(
                        "demo@example.com",
                        "clave-demo"));
    }

    @Test
    void debeExtraerSoloElIdDelUsuario() {

        responseBody = """
                {
                    "id": "123e4567-e89b-12d3-a456-426614174000",
                    "user": {
                        "id": "%s"
                    }
                }
                """.formatted(USER_ID);

        UUID result = authService.authenticate(
                "demo@example.com",
                "clave-demo");

        assertEquals(USER_ID, result);
    }

    @Test
    void debeRechazarCredencialesVacias() {

        assertThrows(
                AuthenticationException.class,
                () -> authService.authenticate("", ""));

        assertNull(requestBody);
    }

    @Test
    void debeRechazarUuidAbreviado() {

        responseBody = """
                {
                    "user": {
                        "id": "1-1-1-1-1"
                    }
                }
                """;

        assertThrows(
                DataAccessException.class,
                () -> authService.authenticate(
                        "demo@example.com",
                        "clave-demo"));
    }
}
