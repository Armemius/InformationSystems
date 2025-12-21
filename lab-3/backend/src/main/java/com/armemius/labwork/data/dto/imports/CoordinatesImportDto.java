package com.armemius.labwork.data.dto.imports;

import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CoordinatesImportDto {
    private Long id; // Существующий объект по ID
    
    // Поля обязательны только если id не указан
    @Min(value = -469, message = "X must be greater than -469")
    private Float x;
    
    @Min(value = -440, message = "Y must be greater than -440")
    private Long y;
}
