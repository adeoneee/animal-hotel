package com.example.report_service.repository;

import com.example.report_service.entity.ReportOperation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportOperationRepository
        extends JpaRepository<ReportOperation, String> {
}