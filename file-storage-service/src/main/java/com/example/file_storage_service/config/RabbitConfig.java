package com.example.file_storage_service.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String REPORT_EXCHANGE = "report.exchange";

    public static final String REPORT_QUEUE = "report.queue";
    public static final String REPORT_ROUTING_KEY = "report.created";

    public static final String DELETE_QUEUE = "report.delete.queue";
    public static final String DELETE_ROUTING_KEY = "report.delete";

    public static final String RESULT_QUEUE = "report.result.queue";
    public static final String RESULT_ROUTING_KEY = "report.result";

    @Bean
    public DirectExchange reportExchange() {
        return new DirectExchange(REPORT_EXCHANGE);
    }

    @Bean
    public Queue reportQueue() {
        return new Queue(REPORT_QUEUE, true);
    }

    @Bean
    public Queue deleteQueue() {
        return new Queue(DELETE_QUEUE, true);
    }

    @Bean
    public Queue resultQueue() {
        return new Queue(RESULT_QUEUE, true);
    }

    @Bean
    public Binding reportBinding(
            Queue reportQueue,
            DirectExchange reportExchange
    ) {
        return BindingBuilder
                .bind(reportQueue)
                .to(reportExchange)
                .with(REPORT_ROUTING_KEY);
    }

    @Bean
    public Binding deleteBinding(
            Queue deleteQueue,
            DirectExchange reportExchange
    ) {
        return BindingBuilder
                .bind(deleteQueue)
                .to(reportExchange)
                .with(DELETE_ROUTING_KEY);
    }

    @Bean
    public Binding resultBinding(
            Queue resultQueue,
            DirectExchange reportExchange
    ) {
        return BindingBuilder
                .bind(resultQueue)
                .to(reportExchange)
                .with(RESULT_ROUTING_KEY);
    }
}