package com.example.report_service.dto;

import com.example.report_service.entity.Animal;
import java.util.List;

public record ReportStartResult(
        String sagaId,
        List<Animal> animals
) {
}