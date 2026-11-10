package com.quickship.expeditions.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.quickship.expeditions.exception.BusinessException;
import com.quickship.expeditions.exception.ResourceNotFoundException;
import com.quickship.expeditions.exception.ServiceIndisponibleException;
import feign.Response;
import feign.codec.ErrorDecoder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Transforme les erreurs HTTP renvoyées par les autres services en exceptions de ce service,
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

    /** Lit le champ "message" du JSON d'erreur (notre ErrorResponse), sinon le texte brut. */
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