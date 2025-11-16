package com.armemius.labwork.data.repository;

import com.armemius.labwork.data.domain.AppUser;
import com.armemius.labwork.data.domain.Uploads;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UploadsRepository extends JpaRepository<Uploads, Long> {

    List<Uploads> findAllByInitiator(AppUser initiator);

    Page<Uploads> findAllByInitiator(AppUser initiator, Pageable pageable);

    long countByInitiator(AppUser initiator);

}
