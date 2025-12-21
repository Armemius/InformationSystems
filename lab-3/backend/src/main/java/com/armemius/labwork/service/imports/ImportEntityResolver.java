package com.armemius.labwork.service.imports;

import com.armemius.labwork.data.domain.Address;
import com.armemius.labwork.data.domain.AppUser;
import com.armemius.labwork.data.domain.Coordinates;
import com.armemius.labwork.data.domain.Location;
import com.armemius.labwork.data.dto.imports.AddressImportDto;
import com.armemius.labwork.data.dto.imports.CoordinatesImportDto;
import com.armemius.labwork.data.dto.imports.LocationImportDto;
import com.armemius.labwork.data.repository.AddressRepository;
import com.armemius.labwork.data.repository.CoordinatesRepository;
import com.armemius.labwork.data.repository.LocationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ImportEntityResolver {

    private final CoordinatesRepository coordinatesRepository;
    private final AddressRepository addressRepository;
    private final LocationRepository locationRepository;

    public Coordinates resolveCoordinates(CoordinatesImportDto dto, AppUser owner) {
        if (dto.getId() != null) {
            return coordinatesRepository.findById(dto.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Coordinates with id " + dto.getId() + " not found"));
        }

        Coordinates coordinates = new Coordinates();
        coordinates.setOwner(owner);
        coordinates.setX(dto.getX());
        coordinates.setY(dto.getY());
        return coordinatesRepository.save(coordinates);
    }

    public Address resolveAddress(AddressImportDto dto, AppUser owner) {
        if (dto.getId() != null) {
            return addressRepository.findById(dto.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Address with id " + dto.getId() + " not found"));
        }

        Address address = new Address();
        address.setOwner(owner);
        address.setStreet(dto.getStreet());
        address.setZipCode(dto.getZipCode());

        Location town = resolveLocation(dto.getTown(), owner);
        address.setTown(town);

        return addressRepository.save(address);
    }

    public Location resolveLocation(LocationImportDto dto, AppUser owner) {
        if (dto.getId() != null) {
            return locationRepository.findById(dto.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Location with id " + dto.getId() + " not found"));
        }

        Location location = new Location();
        location.setOwner(owner);
        location.setX(dto.getX());
        location.setY(dto.getY());
        location.setZ(dto.getZ());
        return locationRepository.save(location);
    }
}
