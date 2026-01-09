package com.armemius.labwork.service;

import com.armemius.labwork.data.domain.AppUser;
import com.armemius.labwork.data.domain.SystemUserRole;
import com.armemius.labwork.data.domain.UploadData;
import com.armemius.labwork.data.domain.UploadStatus;
import com.armemius.labwork.data.domain.Uploads;
import com.armemius.labwork.data.dto.UploadInfoDto;
import com.armemius.labwork.data.repository.UploadsRepository;
import com.armemius.labwork.exceptions.object.ObjectNotFoundException;
import com.armemius.labwork.service.S3Service;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class UploadService {
    private final UploadsRepository uploadsRepository;
    private final S3Service s3Service;

    @Transactional(readOnly = true)
    public List<Uploads> getUploads(AppUser user) {
        if (user.getRole() == SystemUserRole.ROLE_ADMIN) {
            return uploadsRepository.findAll();
        }
        return uploadsRepository.findAllByInitiator(user);
    }

    @Transactional(readOnly = true)
    public Page<UploadInfoDto> getUploadsPaginated(AppUser user, Pageable pageable) {
        Page<Uploads> uploads;
        if (user.getRole() == SystemUserRole.ROLE_ADMIN) {
            uploads = uploadsRepository.findAll(pageable);
        } else {
            uploads = uploadsRepository.findAllByInitiator(user, pageable);
        }
        return uploads.map(this::convertToDto);
    }

    @Transactional(readOnly = true)
    public long getTotalCount(AppUser user) {
        if (user.getRole() == SystemUserRole.ROLE_ADMIN) {
            return uploadsRepository.count();
        }
        return uploadsRepository.countByInitiator(user);
    }

    private UploadInfoDto convertToDto(Uploads upload) {
        return new UploadInfoDto(
                upload.getId(),
                upload.getType(),
                upload.getPayload(),
                upload.getInitiator().getUsername(),
                upload.getUploads()
        );
    }

    @Transactional
    public void createSuccessfulUpload(AppUser user, UploadData data, long count, String fileS3Key) {
        Uploads upload = new Uploads(
                null,
                UploadStatus.SUCCESS,
                data,
                user,
                count,
                fileS3Key
        );
        uploadsRepository.save(upload);
    }

    @Transactional
    public void createFailedUpload(AppUser user, UploadData data) {
        Uploads upload = new Uploads(
                null,
                UploadStatus.FAILED,
                data,
                user,
                null,
                null
        );
        uploadsRepository.save(upload);
    }

    @Transactional(readOnly = true)
    public DownloadedFile downloadUploadFile(Long uploadId, AppUser requester) {
        Uploads upload = uploadsRepository.findById(uploadId)
                .orElseThrow(() -> new ObjectNotFoundException("Upload with id " + uploadId + " not found"));

        if (requester.getRole() != SystemUserRole.ROLE_ADMIN &&
                !Objects.equals(upload.getInitiator().getId(), requester.getId())) {
            throw new ObjectNotFoundException("Upload with id " + uploadId + " not found");
        }

        if (upload.getFileS3Key() == null || upload.getFileS3Key().isBlank()) {
            throw new ObjectNotFoundException("No file is attached to upload with id " + uploadId);
        }

        byte[] data;
        try {
            data = s3Service.download(upload.getFileS3Key());
        } catch (Exception e) {
            throw new ObjectNotFoundException("Stored file for upload " + uploadId + " not found");
        }
        String filename = extractFileName(upload.getFileS3Key(), upload.getPayload());
        return new DownloadedFile(filename, data);
    }

    private String extractFileName(String key, UploadData payload) {
        int idx = key.lastIndexOf('/');
        if (idx >= 0 && idx < key.length() - 1) {
            return key.substring(idx + 1);
        }
        return payload.name().toLowerCase() + ".toml";
    }

    public record DownloadedFile(String filename, byte[] content) {
    }
}
