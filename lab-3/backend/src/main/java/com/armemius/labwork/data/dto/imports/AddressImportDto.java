package com.armemius.labwork.data.dto.imports;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AddressImportDto {
    private Long id; // Существующий объект по ID
    
    // Поля обязательны только если id не указан
    private String street;
    
    @Size(max = 24, message = "Zip code must be at most 24 characters")
    private String zipCode;
    
    @Valid
    private LocationImportDto town;
}
