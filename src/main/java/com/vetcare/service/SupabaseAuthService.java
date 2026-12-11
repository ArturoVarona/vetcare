
package com.vetcare.service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.vetcare.config.AppConfig;
import com.vetcare.exception.AuthenticationException;
import com.vetcare.exception.DataAccessException;

public class SupabaseAuthService implements AuthClient {

    private static final Logger LOGGER =
            Logger.getLogger(SupabaseAuthService.class.getName());

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .enable(DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY);

    private final HttpClient http;
    private final URI endpoint;
    private final String apiKey;

    public SupabaseAuthService() {
        this(
                HttpClient.newBuilder()
                        .connectTimeout(Duration.ofSeconds(10))
                        .build(),
                AppConfig.require("SUPABASE_URL"),
                AppConfig.require("SUPABASE_ANON_KEY")
        );
    }

    public SupabaseAuthService(
            HttpClient http,
            String supabaseUrl,
            String apiKey) {

        this.http = Objects.requireNonNull(http);
        this.apiKey = Objects.requireNonNull(apiKey);

        String baseUrl = Objects.requireNonNull(supabaseUrl);

        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }

        this.endpoint = URI.create(
                baseUrl + "/auth/v1/token?grant_type=password");
    }

    @Override
    public UUID authenticate(String email, String password) {

        if (email == null || email.isBlank()
                || password == null || password.isEmpty()) {

            throw new AuthenticationException(
                    "Credenciales inválidas");
        }

        try {
            String body = MAPPER.writeValueAsString(
                    Map.of(
                            "email", email,
                            "password", password
                    ));

            HttpRequest request = HttpRequest.newBuilder(endpoint)
                    .timeout(Duration.ofSeconds(15))
                    .header("apikey", apiKey)
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();

            HttpResponse<String> response = http.send(
                    request,
                    HttpResponse.BodyHandlers.ofString());

            int status = response.statusCode();

            if (status == 400 || status == 401) {
                throw new AuthenticationException(
                        "Credenciales inválidas");
            }

            if (status == 429) {
                LOGGER.warning(
                        "Límite de solicitudes de autenticación alcanzado");

                throw new DataAccessException(
                        "Demasiados intentos. Intenta más tarde", null);
            }

            if (status != 200) {
                LOGGER.log(Level.SEVERE,
                        "Supabase Auth respondió con estado HTTP: {0}",
                        status);

                throw new DataAccessException(
                        "El servicio de autenticación no está disponible",
                        null);
            }

            return extractUserId(response.body());

        } catch (JsonProcessingException e) {

            LOGGER.warning(
                    "Error al procesar JSON de autenticación");

            throw new DataAccessException(
                    "No se pudo procesar la autenticación", e);

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            LOGGER.warning(
                    "Solicitud de autenticación interrumpida");

            throw new DataAccessException(
                    "La autenticación fue interrumpida", e);

        } catch (IOException e) {

            LOGGER.log(Level.SEVERE,
                    "Error de comunicación con Supabase Auth: {0}",
                    e.getClass().getSimpleName());

            throw new DataAccessException(
                    "No se pudo contactar el servicio de autenticación", e);
        }
    }

    private UUID extractUserId(String json)
            throws JsonProcessingException {

        JsonNode root = MAPPER.readTree(json);

        if (root == null || !root.isObject()) {
            throw invalidResponse();
        }

        JsonNode user = root.path("user");
        JsonNode id = user.path("id");

        if (!user.isObject() || !id.isTextual()) {
            throw invalidResponse();
        }

        String value = id.asText();

        try {
            UUID userId = UUID.fromString(value);

            if (!userId.toString().equalsIgnoreCase(value)) {
                throw invalidResponse();
            }

            return userId;

        } catch (IllegalArgumentException e) {
            throw invalidResponse();
        }
    }

    private DataAccessException invalidResponse() {

        LOGGER.warning(
                "Respuesta de autenticación inválida");

        return new DataAccessException(
                "El servicio devolvió una respuesta inválida", null);
    }
}
