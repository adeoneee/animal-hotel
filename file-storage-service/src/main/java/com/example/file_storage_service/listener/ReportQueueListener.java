package com.example.file_storage_service.listener;

import com.example.file_storage_service.config.RabbitConfig;
import com.example.file_storage_service.service.FileStorageService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
public class ReportQueueListener {

    private static final Logger log =
            LoggerFactory.getLogger(ReportQueueListener.class);

    private final FileStorageService fileStorageService;
    private final RabbitTemplate rabbitTemplate;

    public ReportQueueListener(
            FileStorageService fileStorageService,
            RabbitTemplate rabbitTemplate
    ) {
        this.fileStorageService = fileStorageService;
        this.rabbitTemplate = rabbitTemplate;
    }

    @RabbitListener(queues = RabbitConfig.REPORT_QUEUE)
    public void receiveReport(Message message) {

        String sagaId = getRequiredHeader(message, "sagaId");
        String filename = getHeader(message, "filename");
        String objectKey = getRequiredHeader(message, "objectKey");

        byte[] content = message.getBody();

        if (content.length == 0) {
            sendResult(
                    sagaId,
                    "SAVE_FAILED",
                    filename,
                    objectKey,
                    "Получен пустой CSV-файл"
            );
            return;
        }

        log.info(
                "SAGA {}: received report, filename={}",
                sagaId,
                filename
        );

        try {
            fileStorageService.saveCsv(objectKey, content);

        } catch (Exception e) {
            log.error(
                    "SAGA {}: failed to save report",
                    sagaId,
                    e
            );

            sendResult(
                    sagaId,
                    "SAVE_FAILED",
                    filename,
                    objectKey,
                    e.getMessage()
            );

            return;
        }

        log.info(
                "SAGA {}: report successfully saved to MinIO: {}",
                sagaId,
                objectKey
        );

        sendResult(
                sagaId,
                "STORED",
                filename,
                objectKey,
                null
        );
    }

    @RabbitListener(queues = RabbitConfig.DELETE_QUEUE)
    public void deleteReport(Message message) {

        String sagaId = getRequiredHeader(message, "sagaId");
        String filename = getHeader(message, "filename");
        String objectKey = getRequiredHeader(message, "objectKey");

        log.info(
                "SAGA {}: received compensation command",
                sagaId
        );

        try {
            fileStorageService.deleteCsv(objectKey);

        } catch (Exception e) {
            log.error(
                    "SAGA {}: compensation failed",
                    sagaId,
                    e
            );

            sendResult(
                    sagaId,
                    "DELETE_FAILED",
                    filename,
                    objectKey,
                    e.getMessage()
            );

            return;
        }

        log.info(
                "SAGA {}: compensation completed, deleted {}",
                sagaId,
                objectKey
        );

        sendResult(
                sagaId,
                "DELETED",
                filename,
                objectKey,
                null
        );
    }

    private void sendResult(
            String sagaId,
            String result,
            String filename,
            String objectKey,
            String errorMessage
    ) {
        rabbitTemplate.convertAndSend(
                RabbitConfig.REPORT_EXCHANGE,
                RabbitConfig.RESULT_ROUTING_KEY,
                new byte[0],
                message -> {

                    message.getMessageProperties()
                            .setHeader("sagaId", sagaId);

                    message.getMessageProperties()
                            .setHeader("result", result);

                    message.getMessageProperties()
                            .setHeader("filename", filename);

                    message.getMessageProperties()
                            .setHeader("objectKey", objectKey);

                    if (errorMessage != null) {
                        message.getMessageProperties()
                                .setHeader(
                                        "errorMessage",
                                        errorMessage
                                );
                    }

                    message.getMessageProperties()
                            .setDeliveryMode(
                                    MessageDeliveryMode.PERSISTENT
                            );

                    return message;
                }
        );
    }

    private String getHeader(Message message, String name) {
        Object value = message.getMessageProperties()
                .getHeaders()
                .get(name);

        return value instanceof String
                ? (String) value
                : "animals-report.csv";
    }

    private String getRequiredHeader(Message message, String name) {
        Object value = message.getMessageProperties()
                .getHeaders()
                .get(name);

        if (!(value instanceof String) || ((String) value).isBlank()) {
            throw new IllegalArgumentException(
                    "Отсутствует обязательный заголовок: " + name
            );
        }

        return (String) value;
    }
}