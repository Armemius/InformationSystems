package com.armemius.labwork.service.imports.workflows;

import com.armemius.labwork.data.domain.AppUser;
import com.armemius.labwork.data.dto.imports.AddressImportDto;
import com.armemius.labwork.data.dto.imports.LocationImportDto;
import com.armemius.labwork.service.imports.ImportEntityResolver;
import com.armemius.labwork.service.imports.ImportParser;
import com.armemius.labwork.service.imports.ImportWorkflow;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class AddressImportWorkflow implements ImportWorkflow<AddressImportDto> {

    private final ImportParser parser;
    private final ImportEntityResolver entityResolver;

    @Override
    public String sectionName() {
        return "addresses";
    }

    @Override
    public String itemName() {
        return "Address";
    }

    @Override
    public AddressImportDto parse(Map<String, Object> data) {
        return parser.parseAddress(data);
    }

    @Override
    public String validate(AddressImportDto dto, int index) {
        if (dto.getId() != null) {
            return null;
        }

        if (dto.getStreet() == null || dto.getStreet().isBlank()) {
            return "street is required when id is not specified";
        }
        if (dto.getTown() == null) {
            return "town is required when id is not specified";
        }

        LocationImportDto town = dto.getTown();
        if (town.getId() == null) {
            if (town.getX() == null) {
                return "town x is required when id is not specified";
            }
            if (town.getY() == null) {
                return "town y is required when id is not specified";
            }
            if (town.getZ() == null) {
                return "town z is required when id is not specified";
            }
        }
        return null;
    }

    @Override
    public void persist(AddressImportDto dto, AppUser owner) {
        entityResolver.resolveAddress(dto, owner);
    }
}
