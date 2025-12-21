package com.armemius.labwork.controller;

import com.armemius.labwork.annotations.CurrentUser;
import com.armemius.labwork.annotations.NotifyClients;
import com.armemius.labwork.data.domain.AppUser;
import com.armemius.labwork.data.domain.UploadData;
import com.armemius.labwork.data.dto.imports.ImportResultDto;
import com.armemius.labwork.service.ImportService;
import com.armemius.labwork.service.UploadService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Objects;
import java.util.function.BiFunction;

@RestController
@RequestMapping("/import")
@RequiredArgsConstructor
public class ImportController {

    private final ImportService importService;
    private final UploadService uploadService;

    @PostMapping("/organizations")
    @NotifyClients("Some object was created")
    public ResponseEntity<ImportResultDto> importOrganizations(
            @RequestParam("file") MultipartFile file,
            @CurrentUser AppUser currentUser) {
        return processImport(file, currentUser, UploadData.ORGANISATIONS, importService::importOrganizations);
    }

    @PostMapping("/coordinates")
    @NotifyClients("Some object was created")
    public ResponseEntity<ImportResultDto> importCoordinates(
            @RequestParam("file") MultipartFile file,
            @CurrentUser AppUser currentUser) {
        return processImport(file, currentUser, UploadData.COORDINATES, importService::importCoordinates);
    }

    @PostMapping("/locations")
    @NotifyClients("Some object was created")
    public ResponseEntity<ImportResultDto> importLocations(
            @RequestParam("file") MultipartFile file,
            @CurrentUser AppUser currentUser) {
        return processImport(file, currentUser, UploadData.LOCATIONS, importService::importLocations);
    }

    @PostMapping("/addresses")
    @NotifyClients("Some object was created")
    public ResponseEntity<ImportResultDto> importAddresses(
            @RequestParam("file") MultipartFile file,
            @CurrentUser AppUser currentUser) {
        return processImport(file, currentUser, UploadData.ADDRESSES, importService::importAddresses);
    }

    private ResponseEntity<ImportResultDto> processImport(
            MultipartFile file,
            AppUser currentUser,
            UploadData payload,
            BiFunction<MultipartFile, AppUser, ImportResultDto> importFunction) {

        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(createErrorResult("File is empty"));
        }

        if (!Objects.requireNonNull(file.getOriginalFilename()).endsWith(".toml")) {
            return ResponseEntity.badRequest().body(createErrorResult("File must be in TOML format (.toml extension)"));
        }

        ImportResultDto result = importFunction.apply(file, currentUser);

        if (result.isSuccess()) {
            uploadService.createSuccessfulUpload(currentUser, payload, result.getSuccessCount(), result.getFileS3Key());
            return ResponseEntity.ok(result);
        } else {
            uploadService.createFailedUpload(currentUser, payload);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(result);
        }
    }

    private ImportResultDto createErrorResult(String error) {
        ImportResultDto result = new ImportResultDto();
        result.setSuccess(false);
        result.addError(error);
        return result;
    }
}
