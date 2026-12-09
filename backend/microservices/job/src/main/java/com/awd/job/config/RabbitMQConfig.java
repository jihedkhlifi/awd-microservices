package com.awd.job.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Atelier 4 : configuration RabbitMQ côté producteur (job).
 *
 * job publie sur l'exchange "job.exchange" avec la clé "job.created".
 * La queue "job.created.queue" est liée à cet exchange : elle garde les messages
 * tant que le consommateur (candidat) ne les a pas lus.
 *
 * La queue est aussi déclarée ici (et pas seulement chez candidat) : ainsi elle existe
 * même si candidat n'a jamais démarré, et aucun message n'est perdu.
 */
@Configuration
public class RabbitMQConfig {

    @Value("${app.rabbitmq.exchange}")
    private String exchange;

    @Value("${app.rabbitmq.queue}")
    private String queue;

    @Value("${app.rabbitmq.routing-key}")
    private String routingKey;

    @Bean
    public TopicExchange jobExchange() {
        return new TopicExchange(exchange, true, false); // durable, non supprimé automatiquement
    }

    @Bean
    public Queue jobCreatedQueue() {
        return QueueBuilder.durable(queue).build(); // durable : survit au redémarrage du broker
    }

    @Bean
    public Binding jobCreatedBinding(Queue jobCreatedQueue, TopicExchange jobExchange) {
        return BindingBuilder.bind(jobCreatedQueue).to(jobExchange).with(routingKey);
    }

    /** Messages envoyés en JSON (lisible dans l'interface RabbitMQ), dates au format ISO. */
    @Bean
    public MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}