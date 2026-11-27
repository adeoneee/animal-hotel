package com.example.file_storage_service.controller;

import com.example.file_storage_service.service.FileStorageService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/files")
public class FileDownloadController {

    private final FileStorageService fileStorageService;

    public FileDownloadController(
            FileStorageService fileStorageService
    ) {
        this.fileStorageService = fileStorageService;
    }

    @GetMapping("/reports/{sagaId}")
    public ResponseEntity<byte[]> downloadReport(
            @PathVariable UUID sagaId
    ) throws Exception {

        String objectKey = sagaId + "/animals-report.csv";

        byte[] content = fileStorageService.getCsv(objectKey);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv"))
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"animals-report.csv\""
                )
                .body(content);
    }
}