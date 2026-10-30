
package com.example.file_storage_service.controller;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.example.file_storage_service.service.FileStorageService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/files")
public class FileStorageController {

    private final FileStorageService fileStorageService;

    public FileStorageController(
            FileStorageService fileStorageService) {
        this.fileStorageService = fileStorageService;
    }
    private static final Logger log =
        LoggerFactory.getLogger(FileStorageController.class);

    @PostMapping("/csv")
    public ResponseEntity<String> uploadCsv(
            @RequestParam("file") MultipartFile file) {

        if (file.isEmpty()
                || !file.getOriginalFilename().toLowerCase()
                .endsWith(".csv")) {
            return ResponseEntity.badRequest()
                    .body("Нужен непустой CSV-файл");
        }

        try {
            fileStorageService.saveCsv(
                    file.getOriginalFilename(),
                    file.getBytes()
            );

            log.info("CSV file saved: filename={}, size={} bytes",
                    file.getOriginalFilename(), file.getSize());

            return ResponseEntity.ok(
                    "Файл сохранён: " + file.getOriginalFilename()
            );

        } catch (Exception e) {
            log.error("Failed to save CSV file: filename={}",
                    file.getOriginalFilename(), e);

            return ResponseEntity.internalServerError()
                    .body("Ошибка сохранения файла");
        }
    }
}
