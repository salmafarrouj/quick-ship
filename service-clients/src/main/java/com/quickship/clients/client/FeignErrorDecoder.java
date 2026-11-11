package com.quickship.clients.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.quickship.clients.exception.BusinessException;
import com.quickship.clients.exception.ResourceNotFoundException;
import com.quickship.clients.exception.ServiceIndisponibleException;
import feign.Response;
import feign.codec.ErrorDecoder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Transforme les erreurs HTTP des autres services en exceptions de ce service,
 * en gardant leur message d'origine.
 */
@Component
@RequiredArgsConstructor
public class FeignErrorDecoder implements ErrorDecoder {

    private final ObjectMapper objectMapper;
    private final ErrorDecoder decodeurParDefaut = new ErrorDecoder.Default();

    @Override
    public Exception decode(String methodKey, Response response) {
        String message = lireMessage(response);

        return switch (response.status()) {
            case 404 -> new ResourceNotFoundException(message);
            case 409 -> new BusinessException(message);
            case 503 -> new ServiceIndisponibleException("Service distant indisponible : " + message);
            default -> decodeurParDefaut.decode(methodKey, response);
        };
    }

    private String lireMessage(Response response) {
        if (response.body() == null) {
            return "Erreur HTTP " + response.status();
        }
        try (InputStream body = response.body().asInputStream()) {
            String texte = new String(body.readAllBytes(), StandardCharsets.UTF_8);
            try {
                JsonNode json = objectMapper.readTree(texte);
                JsonNode message = json.get("message");
                return (message != null && !message.isNull()) ? message.asText() : texte;
            } catch (IOException pasDuJson) {
                return texte;
            }
        } catch (IOException e) {
            return "Erreur HTTP " + response.status();
        }
    }
}