package com.armemius.labwork.service.imports.workflows;

import com.armemius.labwork.data.domain.Address;
import com.armemius.labwork.data.domain.AppUser;
import com.armemius.labwork.data.domain.Coordinates;
import com.armemius.labwork.data.domain.Organization;
import com.armemius.labwork.data.dto.imports.AddressImportDto;
import com.armemius.labwork.data.dto.imports.CoordinatesImportDto;
import com.armemius.labwork.data.dto.imports.LocationImportDto;
import com.armemius.labwork.data.dto.imports.OrganizationImportDto;
import com.armemius.labwork.data.repository.OrganizationRepository;
import com.armemius.labwork.service.imports.ImportEntityResolver;
import com.armemius.labwork.service.imports.ImportParser;
import com.armemius.labwork.service.imports.ImportWorkflow;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class OrganizationImportWorkflow implements ImportWorkflow<OrganizationImportDto> {

    private final ImportParser parser;
    private final ImportEntityResolver entityResolver;
    private final OrganizationRepository organizationRepository;

    @Override
    public String sectionName() {
        return "organizations";
    }

    @Override
    public String itemName() {
        return "Organization";
    }

    @Override
    public OrganizationImportDto parse(Map<String, Object> data) {
        return parser.parseOrganization(data);
    }

    @Override
    public String validate(OrganizationImportDto dto, int index) {
        if (dto.getCoordinates() != null) {
            CoordinatesImportDto coords = dto.getCoordinates();
            if (coords.getId() == null) {
                if (coords.getX() == null) {
                    return "Coordinates x is required when id is not specified";
                }
                if (coords.getY() == null) {
                    return "Coordinates y is required when id is not specified";
                }
            }
        }

        if (dto.getOfficialAddress() != null) {
            String error = validateAddress(dto.getOfficialAddress(), "Official address");
            if (error != null) {
                return error;
            }
        }

        if (dto.getPostalAddress() != null) {
            return validateAddress(dto.getPostalAddress(), "Postal address");
        }

        return null;
    }

    @Override
    public void persist(OrganizationImportDto dto, AppUser owner) {
        Organization organization = new Organization();
        organization.setOwner(owner);
        organization.setName(dto.getName());
        organization.setAnnualTurnover(dto.getAnnualTurnover());
        organization.setEmployeesCount(dto.getEmployeesCount());
        organization.setRating(dto.getRating());
        organization.setType(dto.getType());
        organization.setCreationDate(new Date());

        Coordinates coordinates = entityResolver.resolveCoordinates(dto.getCoordinates(), owner);
        organization.setCoordinates(coordinates);

        if (dto.getOfficialAddress() != null) {
            Address officialAddress = entityResolver.resolveAddress(dto.getOfficialAddress(), owner);
            organization.setOfficialAddress(officialAddress);
        }

        if (dto.getPostalAddress() != null) {
            Address postalAddress = entityResolver.resolveAddress(dto.getPostalAddress(), owner);
            organization.setPostalAddress(postalAddress);
        }

        organizationRepository.saveWithValidation(organization);
    }

    private String validateAddress(AddressImportDto dto, String fieldName) {
        if (dto.getId() == null) {
            if (dto.getStreet() == null || dto.getStreet().isBlank()) {
                return fieldName + " street is required when id is not specified";
            }
            if (dto.getTown() == null) {
                return fieldName + " town is required when id is not specified";
            }

            LocationImportDto town = dto.getTown();
            if (town.getId() == null) {
                if (town.getX() == null) {
                    return fieldName + " town x is required when id is not specified";
                }
                if (town.getY() == null) {
                    return fieldName + " town y is required when id is not specified";
                }
                if (town.getZ() == null) {
                    return fieldName + " town z is required when id is not specified";
                }
            }
        }
        return null;
    }
}
