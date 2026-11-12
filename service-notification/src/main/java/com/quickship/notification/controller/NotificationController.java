package com.quickship.notification.controller;

import com.quickship.notification.dto.NotificationResponse;
import com.quickship.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Consultation de l'historique des notifications.
 */
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    /** GET /api/notifications?customerId=1 (filtre optionnel), les plus récentes d'abord */
    @GetMapping
    public List<NotificationResponse> findAll(@RequestParam(required = false) Long customerId) {
        return notificationService.findAll(customerId);
    }

    /** GET /api/notifications/{id} */
    @GetMapping("/{id}")
    public NotificationResponse findById(@PathVariable Long id) {
        return notificationService.findById(id);
    }
}