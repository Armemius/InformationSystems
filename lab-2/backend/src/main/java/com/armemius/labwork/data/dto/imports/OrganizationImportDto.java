package com.armemius.labwork.data.dto.imports;

import com.armemius.labwork.data.domain.OrganizationType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class OrganizationImportDto {
    @NotBlank(message = "Name is required")
    private String name;
    
    @NotNull(message = "Coordinates are required")
    @Valid
    private CoordinatesImportDto coordinates;
    
    @Valid
    private AddressImportDto officialAddress;
    
    @NotNull(message = "Annual turnover is required")
    @Min(value = 0, message = "Annual turnover must be non-negative")
    private Float annualTurnover;
    
    @NotNull(message = "Employees count is required")
    @Min(value = 0, message = "Employees count must be non-negative")
    private Integer employeesCount;
    
    @NotNull(message = "Rating is required")
    @Min(value = 0, message = "Rating must be non-negative")
    private Float rating;
    
    private OrganizationType type;
    
    @Valid
    private AddressImportDto postalAddress;
}
