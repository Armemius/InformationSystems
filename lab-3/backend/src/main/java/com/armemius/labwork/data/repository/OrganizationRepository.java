package com.armemius.labwork.data.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.armemius.labwork.data.domain.Organization;

import jakarta.validation.constraints.NotBlank;

public interface OrganizationRepository extends JpaRepository<Organization, Long>, OrganizationRepositoryCustom {

    Page<Organization> findAllByName(@NotBlank String name, Pageable pageable);

    Long countAllByName(@NotBlank String name);
}
