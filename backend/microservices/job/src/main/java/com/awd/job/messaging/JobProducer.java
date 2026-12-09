package com.awd.job.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Atelier 4 : producteur RabbitMQ.
 *
 * JobService publie un JobCreatedEvent après le save. Grâce à @TransactionalEventListener,
 * le message n'est envoyé qu'une fois la transaction validée : on n'annonce jamais un job
 * qui n'a pas vraiment été enregistré en base.
 */
@Component
public class JobProducer {

    private static final Logger log = LoggerFactory.getLogger(JobProducer.class);

    private final RabbitTemplate rabbitTemplate;

    @Value("${app.rabbitmq.exchange}")
    private String exchange;

    @Value("${app.rabbitmq.routing-key}")
    private String routingKey;

    public JobProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @TransactionalEventListener // phase par défaut : AFTER_COMMIT
    public void onJobCreated(JobCreatedEvent event) {
        try {
            rabbitTemplate.convertAndSend(exchange, routingKey, event);
            log.info(">>> [RabbitMQ] Message envoyé sur {} (clé {}) : job #{} \"{}\"",
                    exchange, routingKey, event.id(), event.name());
        } catch (AmqpException e) {
            // Le job reste créé même si le broker est arrêté
            log.warn(">>> [RabbitMQ] Envoi impossible pour le job #{} : {}", event.id(), e.getMessage());
        }
    }
}