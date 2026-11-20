package com.example.report_service.service;

import com.example.report_service.config.RabbitConfig;
import com.example.report_service.dto.ReportSagaStatusResponse;
import com.example.report_service.dto.ReportStartResult;
import com.example.report_service.entity.Animal;
import com.example.report_service.entity.ReportOperation;
import com.example.report_service.entity.ReportSagaStatus;
import com.example.report_service.repository.ReportOperationRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Service
public class ReportSagaService {

    private static final Logger log =
            LoggerFactory.getLogger(ReportSagaService.class);

    private static final String FILENAME = "animals-report.csv";

    private static final String ANIMAL_SERVICE_URL =
            "http://animal-service:8080/api/animals";

    private final RestTemplate restTemplate;
    private final RabbitTemplate rabbitTemplate;
    private final ReportOperationRepository repository;

    public ReportSagaService(
            RestTemplate restTemplate,
            RabbitTemplate rabbitTemplate,
            ReportOperationRepository repository
    ) {
        this.restTemplate = restTemplate;
        this.rabbitTemplate = rabbitTemplate;
        this.repository = repository;
    }

    public ReportStartResult createAnimalsReport() {

        String sagaId = UUID.randomUUID().toString();

        String objectKey = sagaId + "/" + FILENAME;

        ReportOperation operation = new ReportOperation(
                sagaId,
                ReportSagaStatus.PENDING,
                FILENAME,
                objectKey
        );

        repository.save(operation);

        log.info("SAGA {} started", sagaId);

        try {

            Animal[] animals = restTemplate.getForObject(
                    ANIMAL_SERVICE_URL,
                    Animal[].class
            );

            List<Animal> report = animals == null
                    ? List.of()
                    : Arrays.asList(animals);

            byte[] content = createCsv(report);

            rabbitTemplate.convertAndSend(
                    RabbitConfig.REPORT_EXCHANGE,
                    RabbitConfig.REPORT_ROUTING_KEY,
                    content,
                    message -> {

                        message.getMessageProperties()
                                .setHeader("sagaId", sagaId);

                        message.getMessageProperties()
                                .setHeader("filename", FILENAME);

                        message.getMessageProperties()
                                .setHeader("objectKey", objectKey);

                        message.getMessageProperties()
                                .setContentType("text/csv");

                        message.getMessageProperties()
                                .setDeliveryMode(
                                        MessageDeliveryMode.PERSISTENT
                                );

                        return message;
                    }
            );

            log.info(
                    "SAGA {}: save command sent, records={}",
                    sagaId,
                    report.size()
            );

            return new ReportStartResult(sagaId, report);

        } catch (RuntimeException e) {

            operation.setStatus(ReportSagaStatus.FAILED);
            operation.setErrorMessage(truncate(e.getMessage()));

            repository.save(operation);

            log.error(
                    "SAGA {} failed during report generation",
                    sagaId,
                    e
            );

            throw e;
        }
    }

    public ReportSagaStatusResponse getStatus(String sagaId) {

        ReportOperation operation = findOperation(sagaId);

        return toResponse(operation);
    }

    public ReportSagaStatusResponse compensate(String sagaId) {

        ReportOperation operation = findOperation(sagaId);

        if (operation.getStatus() != ReportSagaStatus.COMPLETED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Компенсация возможна только для завершённой операции"
            );
        }

        operation.setStatus(ReportSagaStatus.COMPENSATING);
        operation.setErrorMessage(null);
        repository.save(operation);

        try {

            rabbitTemplate.convertAndSend(
                    RabbitConfig.REPORT_EXCHANGE,
                    RabbitConfig.DELETE_ROUTING_KEY,
                    new byte[0],
                    message -> {

                        message.getMessageProperties()
                                .setHeader("sagaId", sagaId);

                        message.getMessageProperties()
                                .setHeader(
                                        "filename",
                                        operation.getFilename()
                                );

                        message.getMessageProperties()
                                .setHeader(
                                        "objectKey",
                                        operation.getObjectKey()
                                );

                        message.getMessageProperties()
                                .setDeliveryMode(
                                        MessageDeliveryMode.PERSISTENT
                                );

                        return message;
                    }
            );

            log.info(
                    "SAGA {}: compensation command sent",
                    sagaId
            );

        } catch (RuntimeException e) {

            operation.setStatus(
                    ReportSagaStatus.COMPENSATION_FAILED
            );

            operation.setErrorMessage(truncate(e.getMessage()));

            repository.save(operation);

            throw e;
        }

        return toResponse(operation);
    }

    private ReportOperation findOperation(String sagaId) {

        return repository.findById(sagaId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "SAGA operation not found: " + sagaId
                ));
    }

    private ReportSagaStatusResponse toResponse(
            ReportOperation operation
    ) {

        return new ReportSagaStatusResponse(
                operation.getId(),
                operation.getStatus().name(),
                operation.getFilename(),
                operation.getObjectKey(),
                operation.getErrorMessage(),
                operation.getCreatedAt(),
                operation.getUpdatedAt()
        );
    }

    private byte[] createCsv(List<Animal> animals) {

        StringBuilder csv = new StringBuilder();

        csv.append("id,name,species,ownerName,workerName,")
                .append("checkInDate,plannedCheckOutDate,")
                .append("actualCheckOutDate,status\n");

        for (Animal animal : animals) {

            csv.append(animal.getId()).append(',')
                    .append(escape(animal.getName())).append(',')
                    .append(escape(animal.getSpecies())).append(',')
                    .append(escape(animal.getOwnerName())).append(',')
                    .append(escape(animal.getWorkerName())).append(',')
                    .append(escape(animal.getCheckInDate())).append(',')
                    .append(escape(animal.getPlannedCheckOutDate())).append(',')
                    .append(escape(animal.getActualCheckOutDate())).append(',')
                    .append(escape(animal.getStatus())).append('\n');
        }

        return ("\uFEFF" + csv).getBytes(StandardCharsets.UTF_8);
    }

    private String escape(Object value) {

        if (value == null) {
            return "";
        }

        String text = value.toString();

        if (text.contains(",")
                || text.contains("\"")
                || text.contains("\n")
                || text.contains("\r")) {

            return "\"" + text.replace("\"", "\"\"") + "\"";
        }

        return text;
    }

    private String truncate(String value) {

        if (value == null) {
            return "Неизвестная ошибка";
        }

        return value.length() > 4000
                ? value.substring(0, 4000)
                : value;
    }
}