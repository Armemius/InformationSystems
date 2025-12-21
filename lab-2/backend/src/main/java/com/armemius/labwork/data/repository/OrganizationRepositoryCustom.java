package com.armemius.labwork.data.repository;

import com.armemius.labwork.data.domain.Organization;

/**
 * Custom repository interface for Organization-specific operations
 * that require business validation.
 */
public interface OrganizationRepositoryCustom {

    /**
     * Save an organization with business rule validation.
     * Validates postal address uniqueness before saving.
     *
     * @param organization the organization to save
     * @return the saved organization
     */
    Organization saveWithValidation(Organization organization);
}
