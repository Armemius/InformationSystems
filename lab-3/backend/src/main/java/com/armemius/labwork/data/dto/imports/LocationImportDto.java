package com.armemius.labwork.data.dto.imports;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LocationImportDto {
    private Long id; // Существующий объект по ID
    
    // Поля обязательны только если id не указан
    private Integer x;
    private Float y;
    private Double z;
}
