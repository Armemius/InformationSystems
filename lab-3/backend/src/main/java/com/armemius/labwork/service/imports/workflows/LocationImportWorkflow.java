package com.armemius.labwork.service.imports.workflows;

import com.armemius.labwork.data.domain.AppUser;
import com.armemius.labwork.data.domain.Location;
import com.armemius.labwork.data.dto.imports.LocationImportDto;
import com.armemius.labwork.data.repository.LocationRepository;
import com.armemius.labwork.service.imports.ImportParser;
import com.armemius.labwork.service.imports.ImportWorkflow;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class LocationImportWorkflow implements ImportWorkflow<LocationImportDto> {

    private final ImportParser parser;
    private final LocationRepository locationRepository;

    @Override
    public String sectionName() {
        return "locations";
    }

    @Override
    public String itemName() {
        return "Location";
    }

    @Override
    public LocationImportDto parse(Map<String, Object> data) {
        return parser.parseLocation(data);
    }

    @Override
    public String validate(LocationImportDto dto, int index) {
        if (dto.getX() == null) {
            return "x is required";
        }
        if (dto.getY() == null) {
            return "y is required";
        }
        if (dto.getZ() == null) {
            return "z is required";
        }
        return null;
    }

    @Override
    public void persist(LocationImportDto dto, AppUser owner) {
        Location location = new Location();
        location.setOwner(owner);
        location.setX(dto.getX());
        location.setY(dto.getY());
        location.setZ(dto.getZ());
        locationRepository.save(location);
    }
}
