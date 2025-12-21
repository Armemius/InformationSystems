package com.armemius.labwork.service.imports;

import com.armemius.labwork.data.domain.UploadData;
import com.armemius.labwork.service.S3Service;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class S3ImportHooksFactory {

    private static final String STAGING_PREFIX = "imports/staging";
    private static final String PERMANENT_PREFIX = "imports/data";

    private final S3Service s3Service;

    public TwoPhaseImportCoordinator.TwoPhaseHooks build(MultipartFile file, UploadData payload) {
        String stagedKey = buildKey(STAGING_PREFIX, payload);
        String permanentKey = buildKey(PERMANENT_PREFIX, payload);

        return TwoPhaseImportCoordinator.TwoPhaseHooks.of(
                () -> uploadToStaging(file, stagedKey),
                () -> registerCommit(stagedKey, permanentKey),
                () -> deleteStagingQuietly(stagedKey),
                () -> permanentKey
        );
    }

    private void uploadToStaging(MultipartFile file, String stagedKey) {
        try (InputStream inputStream = file.getInputStream()) {
            s3Service.upload(stagedKey, inputStream, file.getSize());
        } catch (IOException e) {
            throw new RuntimeException("Failed to stage file in S3: " + e.getMessage(), e);
        }
    }

    private void registerCommit(String stagedKey, String permanentKey) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    moveToPermanent(stagedKey, permanentKey);
                }

                @Override
                public void afterCompletion(int status) {
                    if (status != STATUS_COMMITTED) {
                        deleteStagingQuietly(stagedKey);
                    }
                }
            });
        } else {
            moveToPermanent(stagedKey, permanentKey);
        }
    }

    private void moveToPermanent(String stagedKey, String permanentKey) {
        s3Service.move(stagedKey, permanentKey);
    }

    private void deleteStagingQuietly(String stagedKey) {
        try {
            s3Service.delete(stagedKey);
        } catch (Exception ignored) {
        }
    }

    private String buildKey(String prefix, UploadData payload) {
        String timestamp = DateTimeFormatter.ISO_INSTANT.format(Instant.now());
        String random = UUID.randomUUID().toString();
        return prefix + "/" + payload.name().toLowerCase() + "/" + timestamp + "-" + random + ".toml";
    }
}
