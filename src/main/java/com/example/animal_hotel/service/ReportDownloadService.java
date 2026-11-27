package com.example.animal_hotel.service;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@Service
public class ReportDownloadService {

    private final RestClient fileStorageRestClient;
    private final Executor reportDownloadExecutor;

    public ReportDownloadService(
            RestClient fileStorageRestClient,
            @Qualifier("reportDownloadExecutor")
            Executor reportDownloadExecutor
    ) {
        this.fileStorageRestClient = fileStorageRestClient;
        this.reportDownloadExecutor = reportDownloadExecutor;
    }

    public CompletableFuture<byte[]> downloadReport(UUID sagaId) {

        return CompletableFuture.supplyAsync(() -> {

            byte[] content = fileStorageRestClient.get()
                    .uri("/api/files/reports/{sagaId}", sagaId)
                    .retrieve()
                    .body(byte[].class);

            if (content == null || content.length == 0) {
                throw new IllegalStateException(
                        "Файловое хранилище вернуло пустой отчёт"
                );
            }

            return content;

        }, reportDownloadExecutor);
    }
}