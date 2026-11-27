package com.example.animal_hotel.controller;

import com.example.animal_hotel.service.ReportDownloadService;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/animals/reports")
public class ReportDownloadController {

    private final ReportDownloadService reportDownloadService;

    public ReportDownloadController(
            ReportDownloadService reportDownloadService
    ) {
        this.reportDownloadService = reportDownloadService;
    }

    @GetMapping("/{sagaId}/download")
    public CompletableFuture<ResponseEntity<byte[]>> downloadReport(
            @PathVariable UUID sagaId
    ) {

        return reportDownloadService.downloadReport(sagaId)
                .thenApply(content ->
                        ResponseEntity.ok()
                                .contentType(
                                        MediaType.parseMediaType("text/csv")
                                )
                                .header(
                                        HttpHeaders.CONTENT_DISPOSITION,
                                        "attachment; filename=\"animals-report.csv\""
                                )
                                .body(content)
                );
    }
}