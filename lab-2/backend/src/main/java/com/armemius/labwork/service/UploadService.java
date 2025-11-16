package com.armemius.labwork.service;

import com.armemius.labwork.data.domain.AppUser;
import com.armemius.labwork.data.domain.SystemUserRole;
import com.armemius.labwork.data.domain.UploadStatus;
import com.armemius.labwork.data.domain.Uploads;
import com.armemius.labwork.data.repository.UploadsRepository;
import lombok.RequiredArgsConstructor;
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

    @Transactional
    public void createSuccessfulUpload(AppUser user, long count) {
        Uploads upload = new Uploads(
                null,
                UploadStatus.SUCCESS,
                user,
                count
        );
        uploadsRepository.save(upload);
    }

    @Transactional
    public void createFailedUpload(AppUser user) {
        Uploads upload = new Uploads(
                null,
                UploadStatus.FAILED,
                user,
                null
        );
        uploadsRepository.save(upload);
    }
}
