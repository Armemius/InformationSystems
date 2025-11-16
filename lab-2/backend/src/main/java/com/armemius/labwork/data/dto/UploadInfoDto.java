package com.armemius.labwork.data.dto;

import com.armemius.labwork.data.domain.UploadData;
import com.armemius.labwork.data.domain.UploadStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UploadInfoDto {
    private Long id;
    private UploadStatus type;
    private UploadData payload;
    private String username;
    private Long uploads;
}
