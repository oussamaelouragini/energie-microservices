package tn.epi.energie.notification.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.ExchangeBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration RabbitMQ du consommateur d'alertes.
 *
 * <p>Le service ecoute la queue durable {@code alerte.seuil.queue}, liee a
 * l'exchange direct {@code energie.exchange} avec la routing key
 * {@code seuil.depasse}. Le convertisseur JSON Boot 4.2 est
 * {@link JacksonJsonMessageConverter} (Jackson 3).</p>
 */
@Configuration
@EnableRabbit
public class RabbitConfig {

    @Value("${app.rabbit.exchange}")
    private String exchangeName;

    @Value("${app.rabbit.queue}")
    private String queueName;

    @Value("${app.rabbit.routing-key}")
    private String routingKey;

    @Bean
    public DirectExchange energieExchange() {
        return ExchangeBuilder.directExchange(exchangeName).durable(true).build();
    }

    @Bean
    public Queue alerteSeuilQueue() {
        return QueueBuilder.durable(queueName).build();
    }

    @Bean
    public Binding alerteSeuilBinding(Queue alerteSeuilQueue, DirectExchange energieExchange) {
        return BindingBuilder.bind(alerteSeuilQueue).to(energieExchange).with(routingKey);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
