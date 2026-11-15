package com.quickship.expeditions.exception;

import feign.FeignException;
import feign.RetryableException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.client.circuitbreaker.NoFallbackAvailableException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Intercepte les exceptions de tous les contrôleurs
 * et les transforme en réponses JSON claires.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** Ressource introuvable (ici ou dans un autre service) → 404 */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(ResourceNotFoundException ex,
                                                        HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), request, null);
    }

    /** Règle métier violée (ici ou dans un autre service) → 409 */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusiness(BusinessException ex,
                                                        HttpServletRequest request) {
        return build(HttpStatus.CONFLICT, ex.getMessage(), request, null);
    }

    /** Service distant arrêté, délai dépassé ou circuit ouvert (via les fallbacks) → 503 */
    @ExceptionHandler(ServiceIndisponibleException.class)
    public ResponseEntity<ErrorResponse> handleIndisponible(ServiceIndisponibleException ex,
                                                            HttpServletRequest request) {
        return build(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage(), request, null);
    }

    /** V6 : circuit ouvert sur un client sans fallback → 503 immédiat */
    @ExceptionHandler(CallNotPermittedException.class)
    public ResponseEntity<ErrorResponse> handleCircuitOuvert(CallNotPermittedException ex,
                                                             HttpServletRequest request) {
        return build(HttpStatus.SERVICE_UNAVAILABLE,
                "Circuit ouvert : le service distant est momentanément coupé, réessayez dans quelques secondes",
                request, null);
    }

    /** V6 : échec d'un client Feign sans fallback : on traite la vraie cause */
    @ExceptionHandler(NoFallbackAvailableException.class)
    public ResponseEntity<ErrorResponse> handleSansFallback(NoFallbackAvailableException ex,
                                                            HttpServletRequest request) {
        Throwable cause = ex.getCause();
        if (cause instanceof ResourceNotFoundException introuvable) {
            return handleNotFound(introuvable, request);
        }
        if (cause instanceof BusinessException regle) {
            return handleBusiness(regle, request);
        }
        log.warn("Appel distant en échec : {}", cause != null ? cause.getMessage() : ex.getMessage());
        return build(HttpStatus.SERVICE_UNAVAILABLE,
                "Un service distant est indisponible, réessayez plus tard", request, null);
    }

    /** Service distant injoignable (connexion refusée, délai dépassé) → 503 */
    @ExceptionHandler(RetryableException.class)
    public ResponseEntity<ErrorResponse> handleInjoignable(RetryableException ex,
                                                           HttpServletRequest request) {
        log.warn("Service distant injoignable : {}", ex.getMessage());
        return build(HttpStatus.SERVICE_UNAVAILABLE,
                "Un service distant est injoignable, réessayez plus tard", request, null);
    }

    /** Autre erreur renvoyée par un service distant → 502 Bad Gateway */
    @ExceptionHandler(FeignException.class)
    public ResponseEntity<ErrorResponse> handleFeign(FeignException ex, HttpServletRequest request) {
        log.error("Erreur d'un service distant", ex);
        return build(HttpStatus.BAD_GATEWAY,
                "Erreur inattendue d'un service distant (HTTP " + ex.status() + ")", request, null);
    }

    /** Données invalides (@Valid) → 400 avec le détail par champ */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex,
                                                          HttpServletRequest request) {
        Map<String, String> erreurs = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(err -> erreurs.put(err.getField(), err.getDefaultMessage()));
        return build(HttpStatus.BAD_REQUEST, "Données invalides", request, erreurs);
    }

    /** JSON mal formé ou valeur d'enum inconnue → 400 */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadable(HttpMessageNotReadableException ex,
                                                          HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, "Corps de la requête JSON invalide", request, null);
    }

    /** Paramètre d'URL au mauvais format (ex : /api/shipments/abc, ?statut=XYZ) → 400 */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex,
                                                            HttpServletRequest request) {
        String message = "Valeur invalide pour le paramètre '" + ex.getName() + "' : " + ex.getValue();
        return build(HttpStatus.BAD_REQUEST, message, request, null);
    }

    /** Toute autre erreur imprévue → 500, avec la trace dans la console */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("Erreur inattendue sur {}", request.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Erreur interne du serveur", request, null);
    }

    /** Construit la réponse d'erreur au format commun. */
    private ResponseEntity<ErrorResponse> build(HttpStatus status, String message,
                                                HttpServletRequest request,
                                                Map<String, String> erreursValidation) {
        ErrorResponse body = new ErrorResponse(
                LocalDateTime.now(),
                status.value(),
                status.getReasonPhrase(),
                message,
                request.getRequestURI(),
                erreursValidation
        );
        return ResponseEntity.status(status).body(body);
    }
}