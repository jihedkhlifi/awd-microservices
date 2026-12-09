package com.awd.candidat.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Atelier 4 : consommateur RabbitMQ.
 *
 * Chaque message de "job.created.queue" est lu ici puis retiré de la queue (acquittement
 * automatique quand la méthode se termine sans erreur). Si candidat est arrêté, les messages
 * restent en attente (Ready) dans la queue et sont lus au redémarrage.
 */
@Component
public class JobNotificationListener {

    private static final Logger log = LoggerFactory.getLogger(JobNotificationListener.class);

    // Notifications reçues, consultables via GET /mic1/notifications (perdues au redémarrage)
    private final List<JobNotification> notifications = Collections.synchronizedList(new ArrayList<>());

    @RabbitListener(queues = "${app.rabbitmq.queue}")
    public void onJobCreated(JobCreatedEvent job) {
        String message = "Nouvelle offre disponible : " + job.name()
                + " (" + job.category() + ", publiée le " + job.date() + ")";

        log.info("");
        log.info("================ NOTIFICATION CANDIDAT ================");
        log.info("<<< [RabbitMQ] Message reçu de la queue : job #{}", job.id());
        log.info("    {}", message);
        log.info("=======================================================");

        notifications.add(0, new JobNotification(message, job, LocalDateTime.now()));
    }

    public List<JobNotification> getNotifications() {
        synchronized (notifications) {
            return List.copyOf(notifications);
        }
    }
}