package com.example.report_service.dto;

import java.time.LocalDateTime;

public record ReportSagaStatusResponse(
        String id,
        String status,
        String filename,
        String objectKey,
        String errorMessage,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}