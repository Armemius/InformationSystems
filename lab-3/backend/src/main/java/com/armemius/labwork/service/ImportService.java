package com.armemius.labwork.service;

import com.armemius.labwork.data.domain.AppUser;
import com.armemius.labwork.data.domain.UploadData;
import com.armemius.labwork.data.dto.imports.ImportResultDto;
import com.armemius.labwork.service.imports.workflows.AddressImportWorkflow;
import com.armemius.labwork.service.imports.workflows.CoordinatesImportWorkflow;
import com.armemius.labwork.service.imports.workflows.LocationImportWorkflow;
import com.armemius.labwork.service.imports.workflows.OrganizationImportWorkflow;
import com.armemius.labwork.service.imports.S3ImportHooksFactory;
import com.armemius.labwork.service.imports.TwoPhaseImportCoordinator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class ImportService {

    private final TwoPhaseImportCoordinator coordinator;
    private final OrganizationImportWorkflow organizationWorkflow;
    private final CoordinatesImportWorkflow coordinatesWorkflow;
    private final LocationImportWorkflow locationWorkflow;
    private final AddressImportWorkflow addressWorkflow;
    private final S3ImportHooksFactory s3ImportHooksFactory;

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public ImportResultDto importOrganizations(MultipartFile file, AppUser currentUser) {
        return coordinator.process(
                file,
                currentUser,
                organizationWorkflow,
                s3ImportHooksFactory.build(file, UploadData.ORGANISATIONS)
        );
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public ImportResultDto importCoordinates(MultipartFile file, AppUser currentUser) {
        return coordinator.process(
                file,
                currentUser,
                coordinatesWorkflow,
                s3ImportHooksFactory.build(file, UploadData.COORDINATES)
        );
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public ImportResultDto importLocations(MultipartFile file, AppUser currentUser) {
        return coordinator.process(
                file,
                currentUser,
                locationWorkflow,
                s3ImportHooksFactory.build(file, UploadData.LOCATIONS)
        );
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public ImportResultDto importAddresses(MultipartFile file, AppUser currentUser) {
        return coordinator.process(
                file,
                currentUser,
                addressWorkflow,
                s3ImportHooksFactory.build(file, UploadData.ADDRESSES)
        );
    }
}
