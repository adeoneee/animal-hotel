package com.example.report_service.controller;

import com.example.report_service.entity.Animal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

// НАСТРОИТЬ БАЛАНСИРОВКУ ЧТОБЫ ЕСЛИ У МЕНЯ НЕСКОЛЬКО РЕПОРТ СЕРВИСОВ РАСПРЕДЕЛЯЛОСЬ

@RestController
@RequestMapping("/api/reports") 
public class ReportController {

    private static final Logger log =
            LoggerFactory.getLogger(ReportController.class);

    private final RestTemplate restTemplate;

    public ReportController(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @GetMapping("/animals")
    public List<Animal> getAnimalsReport() {
        log.info("TRACE_CHECK traceId={} spanId={}",
                MDC.get("traceId"), MDC.get("spanId"));

        Animal[] animals = restTemplate.getForObject(
                "http://animal-service:8080/api/animals",
                Animal[].class
        );

        List<Animal> report =
                animals == null ? List.of() : Arrays.asList(animals);

        saveReportAsCsv(report);

        return report;
    }

    private void saveReportAsCsv(List<Animal> animals) {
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

        byte[] content = ("\uFEFF" + csv)
            .getBytes(StandardCharsets.UTF_8);

        ByteArrayResource file = new ByteArrayResource(content) {
            @Override
            public String getFilename() {
                return "animals-report.csv";
            }
        };

        HttpHeaders fileHeaders = new HttpHeaders();
        fileHeaders.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        fileHeaders.setContentDispositionFormData(
                "file", "animals-report.csv");

        HttpEntity<ByteArrayResource> fileEntity =
                new HttpEntity<>(file, fileHeaders);

        MultiValueMap<String, Object> body =
                new LinkedMultiValueMap<>();
        body.add("file", fileEntity);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        HttpEntity<MultiValueMap<String, Object>> request =
                new HttpEntity<>(body, headers);

        restTemplate.postForEntity(
                "http://file-storage-service:8082/api/files/csv",
                request,
                String.class
        );

        log.info("CSV report sent to file storage, records={}",
                animals.size());
    }

    private String escape(Object value) {
        if (value == null) {
            return "";
        }

        String text = value.toString();

        if (text.contains(",") || text.contains("\"")
                || text.contains("\n") || text.contains("\r")) {
            return "\"" + text.replace("\"", "\"\"") + "\"";
        }

        return text;
    }
}
