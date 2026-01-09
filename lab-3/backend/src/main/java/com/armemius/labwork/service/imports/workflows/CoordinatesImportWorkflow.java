package com.armemius.labwork.service.imports.workflows;

import com.armemius.labwork.data.domain.AppUser;
import com.armemius.labwork.data.domain.Coordinates;
import com.armemius.labwork.data.dto.imports.CoordinatesImportDto;
import com.armemius.labwork.data.repository.CoordinatesRepository;
import com.armemius.labwork.service.imports.ImportParser;
import com.armemius.labwork.service.imports.ImportWorkflow;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class CoordinatesImportWorkflow implements ImportWorkflow<CoordinatesImportDto> {

    private final ImportParser parser;
    private final CoordinatesRepository coordinatesRepository;

    @Override
    public String sectionName() {
        return "coordinates";
    }

    @Override
    public String itemName() {
        return "Coordinates";
    }

    @Override
    public CoordinatesImportDto parse(Map<String, Object> data) {
        return parser.parseCoordinates(data);
    }

    @Override
    public String validate(CoordinatesImportDto dto, int index) {
        if (dto.getX() == null) {
            return "x is required";
        }
        if (dto.getY() == null) {
            return "y is required";
        }
        return null;
    }

    @Override
    public void persist(CoordinatesImportDto dto, AppUser owner) {
        Coordinates coordinates = new Coordinates();
        coordinates.setOwner(owner);
        coordinates.setX(dto.getX());
        coordinates.setY(dto.getY());
        coordinatesRepository.save(coordinates);
    }
}
