package com.example.animal_hotel.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.support.ContextPropagatingTaskDecorator;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.web.client.RestClient;

import java.util.concurrent.Executor;

@Configuration
public class AsyncConfig {

    @Bean(name = "reportDownloadExecutor")
    public Executor reportDownloadExecutor() {

        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();

        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(5);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("report-download-");

        executor.setTaskDecorator(
                new ContextPropagatingTaskDecorator()
        );

        executor.initialize();

        return executor;
    }

    @Bean
    public RestClient fileStorageRestClient(
            RestClient.Builder builder,
            @Value("${file-storage.base-url}") String baseUrl
    ) {

        return builder
                .baseUrl(baseUrl)
                .build();
    }
}