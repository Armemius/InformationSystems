package com.armemius.labwork.controller;

import com.armemius.labwork.annotations.CurrentUser;
import com.armemius.labwork.annotations.NotifyClients;
import com.armemius.labwork.data.domain.AppUser;
import com.armemius.labwork.data.dto.imports.ImportResultDto;
import com.armemius.labwork.service.ImportService;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Objects;

@RestController
@RequestMapping("/import")
@RequiredArgsConstructor
@Tag(name = "Import", description = "Bulk import of organizations from TOML files")
public class ImportController {

    private final ImportService importService;
    private final com.armemius.labwork.service.UploadService uploadService;

    @PostMapping(value = "/organizations")
    @NotifyClients("Some object was created")
    public ResponseEntity<ImportResultDto> importOrganizations(
            @Parameter(description = "TOML file with organizations data", required = true)
            @RequestParam("file") MultipartFile file,
            @CurrentUser AppUser currentUser) {

        if (file.isEmpty()) {
            ImportResultDto result = new ImportResultDto();
            result.setSuccess(false);
            result.addError("File is empty");
            return ResponseEntity.badRequest().body(result);
        }

        if (!Objects.requireNonNull(file.getOriginalFilename()).endsWith(".toml")) {
            ImportResultDto result = new ImportResultDto();
            result.setSuccess(false);
            result.addError("File must be in TOML format (.toml extension)");
            return ResponseEntity.badRequest().body(result);
        }

        ImportResultDto result = importService.importOrganizations(file, currentUser);

        if (result.isSuccess()) {
            uploadService.createSuccessfulUpload(currentUser, result.getSuccessCount());
            return ResponseEntity.ok(result);
        } else {
            uploadService.createFailedUpload(currentUser);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(result);
        }
    }
}
