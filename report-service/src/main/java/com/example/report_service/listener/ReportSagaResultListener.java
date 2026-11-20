package com.example.report_service.listener;

import com.example.report_service.config.RabbitConfig;
import com.example.report_service.entity.ReportOperation;
import com.example.report_service.entity.ReportSagaStatus;
import com.example.report_service.repository.ReportOperationRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class ReportSagaResultListener {

    private static final Logger log =
            LoggerFactory.getLogger(ReportSagaResultListener.class);

    private final ReportOperationRepository repository;

    public ReportSagaResultListener(
            ReportOperationRepository repository
    ) {
        this.repository = repository;
    }

    @RabbitListener(queues = RabbitConfig.RESULT_QUEUE)
    public void receiveResult(Message message) {

        String sagaId = getRequiredHeader(message, "sagaId");
        String result = getRequiredHeader(message, "result");

        String errorMessage = getHeader(message, "errorMessage");

        ReportOperation operation = repository.findById(sagaId)
                .orElse(null);

        if (operation == null) {
            log.error("Received result for unknown SAGA: {}", sagaId);
            return;
        }

        switch (result) {

            case "STORED" -> {

                if (operation.getStatus() == ReportSagaStatus.PENDING) {

                    operation.setStatus(ReportSagaStatus.COMPLETED);
                    operation.setErrorMessage(null);

                    log.info(
                            "SAGA {} completed successfully",
                            sagaId
                    );
                }
            }

            case "SAVE_FAILED" -> {

                if (operation.getStatus() == ReportSagaStatus.PENDING) {

                    operation.setStatus(ReportSagaStatus.FAILED);
                    operation.setErrorMessage(errorMessage);

                    log.error(
                            "SAGA {} failed while saving file: {}",
                            sagaId,
                            errorMessage
                    );
                }
            }

            case "DELETED" -> {

                if (operation.getStatus() == ReportSagaStatus.COMPENSATING) {

                    operation.setStatus(ReportSagaStatus.COMPENSATED);
                    operation.setErrorMessage(null);

                    log.info(
                            "SAGA {} compensated successfully",
                            sagaId
                    );
                }
            }

            case "DELETE_FAILED" -> {

                if (operation.getStatus() == ReportSagaStatus.COMPENSATING) {

                    operation.setStatus(
                            ReportSagaStatus.COMPENSATION_FAILED
                    );

                    operation.setErrorMessage(errorMessage);

                    log.error(
                            "SAGA {} compensation failed: {}",
                            sagaId,
                            errorMessage
                    );
                }
            }

            default -> {
                log.warn(
                        "SAGA {}: unknown result received: {}",
                        sagaId,
                        result
                );
                return;
            }
        }

        repository.save(operation);
    }

    private String getRequiredHeader(Message message, String name) {

        Object value = message.getMessageProperties()
                .getHeaders()
                .get(name);

        if (!(value instanceof String) || ((String) value).isBlank()) {
            throw new IllegalArgumentException(
                    "Отсутствует заголовок: " + name
            );
        }

        return (String) value;
    }

    private String getHeader(Message message, String name) {

        Object value = message.getMessageProperties()
                .getHeaders()
                .get(name);

        return value instanceof String
                ? (String) value
                : null;
    }
}