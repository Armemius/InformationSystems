package com.armemius.labwork.data.repository;

import com.armemius.labwork.data.domain.AppUser;
import com.armemius.labwork.data.domain.Uploads;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UploadsRepository extends JpaRepository<Uploads, Long> {

    List<Uploads> findAllByInitiator(AppUser initiator);

}
