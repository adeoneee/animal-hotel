package com.example.report_service.controller;

import com.example.report_service.dto.ReportSagaStatusResponse;
import com.example.report_service.dto.ReportStartResult;
import com.example.report_service.entity.Animal;
import com.example.report_service.service.ReportSagaService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private static final Logger log =
            LoggerFactory.getLogger(ReportController.class);

    private final ReportSagaService reportSagaService;

    public ReportController(ReportSagaService reportSagaService) {
        this.reportSagaService = reportSagaService;
    }

    @GetMapping("/animals")
    public ResponseEntity<List<Animal>> getAnimalsReport() {

        log.info(
                "TRACE_CHECK traceId={} spanId={}",
                MDC.get("traceId"),
                MDC.get("spanId")
        );

        ReportStartResult result =
                reportSagaService.createAnimalsReport();

        return ResponseEntity.ok()
                .header("X-Saga-Id", result.sagaId())
                .header("X-Saga-Status", "PENDING")
                .body(result.animals());
    }

    @GetMapping("/saga/{sagaId}")
    public ReportSagaStatusResponse getSagaStatus(
            @PathVariable String sagaId
    ) {
        return reportSagaService.getStatus(sagaId);
    }

    @PostMapping("/saga/{sagaId}/compensate")
    public ResponseEntity<ReportSagaStatusResponse> compensate(
            @PathVariable String sagaId
    ) {
        return ResponseEntity.accepted()
                .body(reportSagaService.compensate(sagaId));
    }
}