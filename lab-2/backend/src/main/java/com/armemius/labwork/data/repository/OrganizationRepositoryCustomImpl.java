package com.armemius.labwork.data.repository;

import com.armemius.labwork.data.domain.Organization;
import com.armemius.labwork.exceptions.object.DuplicatePostalAddressException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Repository;

/**
 * Custom repository implementation that adds business validation
 * before persisting Organization entities.
 */
@Repository
public class OrganizationRepositoryCustomImpl implements OrganizationRepositoryCustom {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Organization saveWithValidation(Organization organization) {
        validateUniquePostalAddress(organization);

        if (organization.getId() == null) {
            entityManager.persist(organization);
            return organization;
        } else {
            return entityManager.merge(organization);
        }
    }

    private void validateUniquePostalAddress(Organization organization) {
        if (organization.getPostalAddress() == null) {
            return;
        }

        Long postalAddressId = organization.getPostalAddress().getId();
        if (postalAddressId == null) {
            return;
        }

        String jpql = "SELECT COUNT(o) FROM Organization o WHERE o.postalAddress.id = :postalAddressId";
        if (organization.getId() != null) {
            jpql += " AND o.id != :organizationId";
        }

        TypedQuery<Long> query = entityManager.createQuery(jpql, Long.class)
                .setParameter("postalAddressId", postalAddressId);

        if (organization.getId() != null) {
            query.setParameter("organizationId", organization.getId());
        }

        Long count = query.getSingleResult();
        if (count > 0) {
            throw new DuplicatePostalAddressException(
                    "Postal address with ID " + postalAddressId + " is already assigned to another organization"
            );
        }
    }
}
