package com.awd.candidat.controller;

import com.awd.candidat.messaging.JobNotification;
import com.awd.candidat.messaging.JobNotificationListener;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/mic1/notifications")
@Tag(name = "Notifications", description = "Atelier 4 : offres reçues de job via RabbitMQ")
public class NotificationController {

    private final JobNotificationListener listener;

    public NotificationController(JobNotificationListener listener) {
        this.listener = listener;
    }

    @GetMapping
    @Operation(summary = "Notifications reçues depuis le démarrage (la plus récente en premier)")
    public List<JobNotification> findAll() {
        return listener.getNotifications();
    }
}