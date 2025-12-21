package com.armemius.labwork.service;

import com.armemius.labwork.data.domain.AppUser;
import com.armemius.labwork.data.domain.SystemUserRole;
import com.armemius.labwork.data.domain.UploadData;
import com.armemius.labwork.data.domain.UploadStatus;
import com.armemius.labwork.data.domain.Uploads;
import com.armemius.labwork.data.dto.UploadInfoDto;
import com.armemius.labwork.data.repository.UploadsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UploadService {
    private final UploadsRepository uploadsRepository;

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
    public void createSuccessfulUpload(AppUser user, UploadData data, long count) {
        Uploads upload = new Uploads(
                null,
                UploadStatus.SUCCESS,
                data,
                user,
                count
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
                null
        );
        uploadsRepository.save(upload);
    }
}
