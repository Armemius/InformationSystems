package com.armemius.labwork.controller;

import com.armemius.labwork.annotations.CurrentUser;
import com.armemius.labwork.data.domain.AppUser;
import com.armemius.labwork.data.dto.SimpleSuccessDto;
import com.armemius.labwork.data.dto.UploadInfoDto;
import com.armemius.labwork.service.UploadService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.core.io.ByteArrayResource;

import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("/uploads")
@RequiredArgsConstructor
public class UploadController {

    private final UploadService uploadService;

    @GetMapping
    @Operation(
            summary = "Get list of uploads",
            description = "Get list of all uploads with pagination and optional sorting. Admin sees all uploads, regular users see only their own."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "List of uploads was successfully retrieved"),
            @ApiResponse(responseCode = "400", description = "Validation or other errors")
    })
    public ResponseEntity<List<UploadInfoDto>> getAll(
            @CurrentUser @Parameter(hidden = true) AppUser user,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "desc") String sort
    ) {
        return ResponseEntity.ok(uploadService.getUploadsPaginated(
                user,
                PageRequest.of(
                        page,
                        size,
                        Objects.equals(sort, "asc") ?
                                Sort.by(sortBy).ascending() :
                                Sort.by(sortBy).descending()
                )
        ).toList());
    }

    @GetMapping("/total")
    @Operation(
            summary = "Get total uploads count",
            description = "Get count of all uploads. Admin sees total count, regular users see only their own count."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Total count was successfully retrieved"),
            @ApiResponse(responseCode = "400", description = "Validation or other errors")
    })
    public ResponseEntity<SimpleSuccessDto<Long>> getTotalCount(
            @CurrentUser @Parameter(hidden = true) AppUser user
    ) {
        return ResponseEntity.ok(new SimpleSuccessDto<>(
                uploadService.getTotalCount(user)
        ));
    }

    @GetMapping("/{id}/file")
    @Operation(
            summary = "Download uploaded file by id",
            description = "Admin can download any file, regular users can download only their own uploads."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "File downloaded successfully"),
            @ApiResponse(responseCode = "404", description = "Upload not found or access denied")
    })
    public ResponseEntity<ByteArrayResource> downloadFile(
            @CurrentUser @Parameter(hidden = true) AppUser user,
            @PathVariable Long id
    ) {
        UploadService.DownloadedFile file = uploadService.downloadUploadFile(id, user);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + file.filename() + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .contentLength(file.content().length)
                .body(new ByteArrayResource(file.content()));
    }
}

