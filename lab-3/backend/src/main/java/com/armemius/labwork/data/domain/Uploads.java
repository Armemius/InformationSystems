package com.armemius.labwork.data.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

@Entity
@Cache(usage = CacheConcurrencyStrategy.READ_ONLY)
@Data
@Table(name = "uploads")
@AllArgsConstructor
@NoArgsConstructor
public class Uploads {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    @Min(value = 0)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false)
    private UploadStatus type;

    @Enumerated(EnumType.STRING)
    @Column(name = "payload", nullable = false)
    private UploadData payload;

    @ManyToOne
    @JoinColumn(name = "initiator_id", nullable = false)
    private AppUser initiator;

    @Column(name = "uploads")
    private Long uploads;

    @Column(name = "fileS3Key")
    private String fileS3Key;
}
