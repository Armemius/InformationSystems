package com.armemius.labwork.data.domain;

import com.armemius.labwork.service.abstractions.Owned;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

import java.util.ArrayList;
import java.util.List;


@Entity
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
@Data
@Table(name = "coordinates")
@AllArgsConstructor
@NoArgsConstructor
public class Coordinates implements Owned {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "owner_id")
    private AppUser owner;

    @Column(name = "x", nullable = false)
    @Min(value = -469)
    @NotNull
    private float x;

    @Column(name = "y", nullable = false)
    @Min(value = -440)
    @NotNull
    private Long y;

    @OneToMany(mappedBy = "coordinates", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Organization> correspondingOrganizations = new ArrayList<>();

}
