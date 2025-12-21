package com.armemius.labwork.service.imports;

import com.armemius.labwork.data.domain.OrganizationType;
import com.armemius.labwork.data.dto.imports.AddressImportDto;
import com.armemius.labwork.data.dto.imports.CoordinatesImportDto;
import com.armemius.labwork.data.dto.imports.LocationImportDto;
import com.armemius.labwork.data.dto.imports.OrganizationImportDto;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class ImportParser {

    public OrganizationImportDto parseOrganization(Map<String, Object> data) {
        OrganizationImportDto dto = new OrganizationImportDto();

        dto.setName((String) data.get("name"));
        dto.setAnnualTurnover(convertToFloat(data.get("annual_turnover")));
        dto.setEmployeesCount(convertToInteger(data.get("employees_count")));
        dto.setRating(convertToFloat(data.get("rating")));

        String typeStr = (String) data.get("type");
        if (typeStr != null) {
            dto.setType(OrganizationType.valueOf(typeStr));
        }

        Map<String, Object> coordsData = castToMap(data.get("coordinates"));
        if (coordsData != null) {
            dto.setCoordinates(parseCoordinates(coordsData));
        }

        Map<String, Object> officialAddressData = castToMap(data.get("official_address"));
        if (officialAddressData != null) {
            dto.setOfficialAddress(parseAddress(officialAddressData));
        }

        Map<String, Object> postalAddressData = castToMap(data.get("postal_address"));
        if (postalAddressData != null) {
            dto.setPostalAddress(parseAddress(postalAddressData));
        }

        return dto;
    }

    public CoordinatesImportDto parseCoordinates(Map<String, Object> data) {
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

    public AddressImportDto parseAddress(Map<String, Object> data) {
        AddressImportDto dto = new AddressImportDto();

        Long id = convertToLong(data.get("id"));
        if (id != null) {
            dto.setId(id);
        } else {
            dto.setStreet((String) data.get("street"));
            dto.setZipCode((String) data.get("zip_code"));

            Map<String, Object> townData = castToMap(data.get("town"));
            if (townData != null) {
                dto.setTown(parseLocation(townData));
            }
        }

        return dto;
    }

    public LocationImportDto parseLocation(Map<String, Object> data) {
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

    @SuppressWarnings("unchecked")
    private Map<String, Object> castToMap(Object value) {
        if (value instanceof Map<?, ?> map) {
            return (Map<String, Object>) map;
        }
        return null;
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
}
