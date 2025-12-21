package com.armemius.labwork.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.web.multipart.MultipartFile;

import com.armemius.labwork.data.domain.Address;
import com.armemius.labwork.data.domain.AppUser;
import com.armemius.labwork.data.domain.Coordinates;
import com.armemius.labwork.data.domain.Location;
import com.armemius.labwork.data.domain.Organization;
import com.armemius.labwork.data.domain.OrganizationType;
import com.armemius.labwork.data.dto.imports.AddressImportDto;
import com.armemius.labwork.data.dto.imports.CoordinatesImportDto;
import com.armemius.labwork.data.dto.imports.ImportResultDto;
import com.armemius.labwork.data.dto.imports.LocationImportDto;
import com.armemius.labwork.data.dto.imports.OrganizationImportDto;
import com.armemius.labwork.data.repository.AddressRepository;
import com.armemius.labwork.data.repository.CoordinatesRepository;
import com.armemius.labwork.data.repository.LocationRepository;
import com.armemius.labwork.data.repository.OrganizationRepository;
import com.armemius.labwork.exceptions.object.DuplicatePostalAddressException;
import com.moandjiezana.toml.Toml;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ImportService {

    private final OrganizationRepository organizationRepository;
    private final CoordinatesRepository coordinatesRepository;
    private final AddressRepository addressRepository;
    private final LocationRepository locationRepository;
    private final Validator validator;

    @Transactional
    public ImportResultDto importOrganizations(MultipartFile file, AppUser currentUser) {
        ImportResultDto result = new ImportResultDto();
        result.setSuccess(false);
        result.setProcessedCount(0);
        result.setSuccessCount(0);

        try {
            String content = new String(file.getBytes(), StandardCharsets.UTF_8);
            Toml toml = new Toml().read(content);

            List<Map<String, Object>> organizationsData = toml.getList("organizations");

            if (organizationsData == null || organizationsData.isEmpty()) {
                result.addError("No organizations found in TOML file");
                TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                return result;
            }

            result.setProcessedCount(organizationsData.size());

            List<OrganizationImportDto> dtos = new ArrayList<>();
            for (int i = 0; i < organizationsData.size(); i++) {
                Map<String, Object> orgData = organizationsData.get(i);
                try {
                    OrganizationImportDto dto = parseOrganization(orgData);

                    String customError = validateDto(dto);
                    if (customError != null) {
                        result.addError("Organization #" + (i + 1) + ": " + customError);
                        TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                        return result;
                    }

                    Set<ConstraintViolation<OrganizationImportDto>> violations = validator.validate(dto);
                    if (!violations.isEmpty()) {
                        String errors = violations.stream().map(ConstraintViolation::getMessage).collect(Collectors.joining(", "));
                        result.addError("Organization #" + (i + 1) + ": " + errors);
                        TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                        return result;
                    }

                    dtos.add(dto);
                } catch (Exception e) {
                    result.addError("Organization #" + (i + 1) + ": " + e.getMessage());
                    TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                    return result;
                }
            }

            for (int i = 0; i < dtos.size(); i++) {
                OrganizationImportDto dto = dtos.get(i);
                Organization organization = convertToEntity(dto, currentUser);
                try {
                    organizationRepository.saveWithValidation(organization);
                } catch (DuplicatePostalAddressException e) {
                    result.addError("Organization #" + (i + 1) + ": " + e.getMessage());
                    TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                    return result;
                }
                result.setSuccessCount(result.getSuccessCount() + 1);
            }

            result.setSuccess(true);

        } catch (IOException e) {
            result.addError("Error reading file: " + e.getMessage());
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
        } catch (Exception e) {
            result.addError("Error importing organizations: " + e.getMessage());
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
        }
        
        return result;
    }

    @SuppressWarnings("unchecked")
    private OrganizationImportDto parseOrganization(Map<String, Object> data) {
        OrganizationImportDto dto = new OrganizationImportDto();

        dto.setName((String) data.get("name"));
        dto.setAnnualTurnover(convertToFloat(data.get("annual_turnover")));
        dto.setEmployeesCount(convertToInteger(data.get("employees_count")));
        dto.setRating(convertToFloat(data.get("rating")));

        String typeStr = (String) data.get("type");
        if (typeStr != null) {
            dto.setType(OrganizationType.valueOf(typeStr));
        }

        Map<String, Object> coordsData = (Map<String, Object>) data.get("coordinates");
        if (coordsData != null) {
            dto.setCoordinates(parseCoordinates(coordsData));
        }

        Map<String, Object> officialAddressData = (Map<String, Object>) data.get("official_address");
        if (officialAddressData != null) {
            dto.setOfficialAddress(parseAddress(officialAddressData));
        }

        Map<String, Object> postalAddressData = (Map<String, Object>) data.get("postal_address");
        if (postalAddressData != null) {
            dto.setPostalAddress(parseAddress(postalAddressData));
        }

        return dto;
    }

    private CoordinatesImportDto parseCoordinates(Map<String, Object> data) {
        CoordinatesImportDto dto = new CoordinatesImportDto();

        Long id = convertToLong(data.get("id"));
        if (id != null) {
            dto.setId(id);
        } else {
            dto.setX(convertToFloat(data.get("x")));
            dto.setY(convertToLong(data.get("y")));
        }

        return dto;
    }

    @SuppressWarnings("unchecked")
    private AddressImportDto parseAddress(Map<String, Object> data) {
        AddressImportDto dto = new AddressImportDto();

        Long id = convertToLong(data.get("id"));
        if (id != null) {
            dto.setId(id);
        } else {
            dto.setStreet((String) data.get("street"));
            dto.setZipCode((String) data.get("zip_code"));

            Map<String, Object> townData = (Map<String, Object>) data.get("town");
            if (townData != null) {
                dto.setTown(parseLocation(townData));
            }
        }

        return dto;
    }

    private LocationImportDto parseLocation(Map<String, Object> data) {
        LocationImportDto dto = new LocationImportDto();

        Long id = convertToLong(data.get("id"));
        if (id != null) {
            dto.setId(id);
        } else {
            dto.setX(convertToInteger(data.get("x")));
            dto.setY(convertToFloat(data.get("y")));
            dto.setZ(convertToDouble(data.get("z")));
        }

        return dto;
    }

    private Organization convertToEntity(OrganizationImportDto dto, AppUser owner) {
        Organization organization = new Organization();
        organization.setOwner(owner);
        organization.setName(dto.getName());
        organization.setAnnualTurnover(dto.getAnnualTurnover());
        organization.setEmployeesCount(dto.getEmployeesCount());
        organization.setRating(dto.getRating());
        organization.setType(dto.getType());
        organization.setCreationDate(new Date());

        Coordinates coordinates = getOrCreateCoordinates(dto.getCoordinates(), owner);
        organization.setCoordinates(coordinates);

        if (dto.getOfficialAddress() != null) {
            Address officialAddress = getOrCreateAddress(dto.getOfficialAddress(), owner);
            organization.setOfficialAddress(officialAddress);
        }

        if (dto.getPostalAddress() != null) {
            Address postalAddress = getOrCreateAddress(dto.getPostalAddress(), owner);
            organization.setPostalAddress(postalAddress);
        }

        return organization;
    }

    private Coordinates getOrCreateCoordinates(CoordinatesImportDto dto, AppUser owner) {
        if (dto.getId() != null) {
            return coordinatesRepository.findById(dto.getId()).orElseThrow(() -> new IllegalArgumentException("Coordinates with id " + dto.getId() + " not found"));
        }

        Coordinates coordinates = new Coordinates();
        coordinates.setOwner(owner);
        coordinates.setX(dto.getX());
        coordinates.setY(dto.getY());
        return coordinatesRepository.save(coordinates);
    }

    private Address getOrCreateAddress(AddressImportDto dto, AppUser owner) {
        if (dto.getId() != null) {
            return addressRepository.findById(dto.getId()).orElseThrow(() -> new IllegalArgumentException("Address with id " + dto.getId() + " not found"));
        }

        Address address = new Address();
        address.setOwner(owner);
        address.setStreet(dto.getStreet());
        address.setZipCode(dto.getZipCode());

        Location town = getOrCreateLocation(dto.getTown(), owner);
        address.setTown(town);

        return addressRepository.save(address);
    }

    private Location getOrCreateLocation(LocationImportDto dto, AppUser owner) {
        if (dto.getId() != null) {
            return locationRepository.findById(dto.getId()).orElseThrow(() -> new IllegalArgumentException("Location with id " + dto.getId() + " not found"));
        }

        Location location = new Location();
        location.setOwner(owner);
        location.setX(dto.getX());
        location.setY(dto.getY());
        location.setZ(dto.getZ());
        return locationRepository.save(location);
    }

    private Float convertToFloat(Object value) {
        if (value == null) return null;
        if (value instanceof Number) {
            return ((Number) value).floatValue();
        }
        return Float.parseFloat(value.toString());
    }

    private Integer convertToInteger(Object value) {
        if (value == null) return null;
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        return Integer.parseInt(value.toString());
    }

    private Long convertToLong(Object value) {
        if (value == null) return null;
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        return Long.parseLong(value.toString());
    }

    private Double convertToDouble(Object value) {
        if (value == null) return null;
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        return Double.parseDouble(value.toString());
    }

    private String validateDto(OrganizationImportDto dto) {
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
            if (error != null) return error;
        }

        if (dto.getPostalAddress() != null) {
            return validateAddress(dto.getPostalAddress(), "Postal address");
        }

        return null;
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

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public ImportResultDto importCoordinates(MultipartFile file, AppUser currentUser) {
        ImportResultDto result = new ImportResultDto();
        result.setSuccess(false);
        result.setProcessedCount(0);
        result.setSuccessCount(0);

        try {
            String content = new String(file.getBytes(), StandardCharsets.UTF_8);
            Toml toml = new Toml().read(content);

            List<Map<String, Object>> coordinatesData = toml.getList("coordinates");

            if (coordinatesData == null || coordinatesData.isEmpty()) {
                result.addError("No coordinates found in TOML file");
                TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                return result;
            }

            result.setProcessedCount(coordinatesData.size());

            List<CoordinatesImportDto> dtos = new ArrayList<>();
            for (int i = 0; i < coordinatesData.size(); i++) {
                Map<String, Object> coordData = coordinatesData.get(i);
                try {
                    CoordinatesImportDto dto = parseCoordinates(coordData);

                    if (dto.getX() == null) {
                        result.addError("Coordinates #" + (i + 1) + ": x is required");
                        TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                        return result;
                    }
                    if (dto.getY() == null) {
                        result.addError("Coordinates #" + (i + 1) + ": y is required");
                        TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                        return result;
                    }

                    Set<ConstraintViolation<CoordinatesImportDto>> violations = validator.validate(dto);
                    if (!violations.isEmpty()) {
                        String errors = violations.stream().map(ConstraintViolation::getMessage).collect(Collectors.joining(", "));
                        result.addError("Coordinates #" + (i + 1) + ": " + errors);
                        TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                        return result;
                    }

                    dtos.add(dto);
                } catch (Exception e) {
                    result.addError("Coordinates #" + (i + 1) + ": " + e.getMessage());
                    TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                    return result;
                }
            }

            for (CoordinatesImportDto dto : dtos) {
                Coordinates coordinates = new Coordinates();
                coordinates.setOwner(currentUser);
                coordinates.setX(dto.getX());
                coordinates.setY(dto.getY());
                coordinatesRepository.save(coordinates);
                result.setSuccessCount(result.getSuccessCount() + 1);
            }

            result.setSuccess(true);

        } catch (IOException e) {
            result.addError("Error reading file: " + e.getMessage());
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
        } catch (Exception e) {
            result.addError("Error importing coordinates: " + e.getMessage());
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
        }

        return result;
    }

    @Transactional
    public ImportResultDto importLocations(MultipartFile file, AppUser currentUser) {
        ImportResultDto result = new ImportResultDto();
        result.setSuccess(false);
        result.setProcessedCount(0);
        result.setSuccessCount(0);

        try {
            String content = new String(file.getBytes(), StandardCharsets.UTF_8);
            Toml toml = new Toml().read(content);

            List<Map<String, Object>> locationsData = toml.getList("locations");

            if (locationsData == null || locationsData.isEmpty()) {
                result.addError("No locations found in TOML file");
                TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                return result;
            }

            result.setProcessedCount(locationsData.size());

            List<LocationImportDto> dtos = new ArrayList<>();
            for (int i = 0; i < locationsData.size(); i++) {
                Map<String, Object> locData = locationsData.get(i);
                try {
                    LocationImportDto dto = parseLocation(locData);

                    if (dto.getX() == null) {
                        result.addError("Location #" + (i + 1) + ": x is required");
                        TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                        return result;
                    }
                    if (dto.getY() == null) {
                        result.addError("Location #" + (i + 1) + ": y is required");
                        TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                        return result;
                    }
                    if (dto.getZ() == null) {
                        result.addError("Location #" + (i + 1) + ": z is required");
                        TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                        return result;
                    }

                    Set<ConstraintViolation<LocationImportDto>> violations = validator.validate(dto);
                    if (!violations.isEmpty()) {
                        String errors = violations.stream().map(ConstraintViolation::getMessage).collect(Collectors.joining(", "));
                        result.addError("Location #" + (i + 1) + ": " + errors);
                        TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                        return result;
                    }

                    dtos.add(dto);
                } catch (Exception e) {
                    result.addError("Location #" + (i + 1) + ": " + e.getMessage());
                    TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                    return result;
                }
            }

            for (LocationImportDto dto : dtos) {
                Location location = new Location();
                location.setOwner(currentUser);
                location.setX(dto.getX());
                location.setY(dto.getY());
                location.setZ(dto.getZ());
                locationRepository.save(location);
                result.setSuccessCount(result.getSuccessCount() + 1);
            }

            result.setSuccess(true);

        } catch (IOException e) {
            result.addError("Error reading file: " + e.getMessage());
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
        } catch (Exception e) {
            result.addError("Error importing locations: " + e.getMessage());
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
        }

        return result;
    }

    @Transactional
    public ImportResultDto importAddresses(MultipartFile file, AppUser currentUser) {
        ImportResultDto result = new ImportResultDto();
        result.setSuccess(false);
        result.setProcessedCount(0);
        result.setSuccessCount(0);

        try {
            String content = new String(file.getBytes(), StandardCharsets.UTF_8);
            Toml toml = new Toml().read(content);

            List<Map<String, Object>> addressesData = toml.getList("addresses");

            if (addressesData == null || addressesData.isEmpty()) {
                result.addError("No addresses found in TOML file");
                TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                return result;
            }

            result.setProcessedCount(addressesData.size());

            List<AddressImportDto> dtos = new ArrayList<>();
            for (int i = 0; i < addressesData.size(); i++) {
                Map<String, Object> addrData = addressesData.get(i);
                try {
                    AddressImportDto dto = parseAddress(addrData);

                    String error = validateAddress(dto, "Address #" + (i + 1));
                    if (error != null) {
                        result.addError(error);
                        TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                        return result;
                    }

                    Set<ConstraintViolation<AddressImportDto>> violations = validator.validate(dto);
                    if (!violations.isEmpty()) {
                        String errors = violations.stream().map(ConstraintViolation::getMessage).collect(Collectors.joining(", "));
                        result.addError("Address #" + (i + 1) + ": " + errors);
                        TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                        return result;
                    }

                    dtos.add(dto);
                } catch (Exception e) {
                    result.addError("Address #" + (i + 1) + ": " + e.getMessage());
                    TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                    return result;
                }
            }

            for (AddressImportDto dto : dtos) {
                Location town = getOrCreateLocation(dto.getTown(), currentUser);
                
                Address address = new Address();
                address.setOwner(currentUser);
                address.setStreet(dto.getStreet());
                address.setZipCode(dto.getZipCode());
                address.setTown(town);
                addressRepository.save(address);
                result.setSuccessCount(result.getSuccessCount() + 1);
            }

            result.setSuccess(true);

        } catch (IOException e) {
            result.addError("Error reading file: " + e.getMessage());
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
        } catch (Exception e) {
            result.addError("Error importing addresses: " + e.getMessage());
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
        }

        return result;
    }
}
