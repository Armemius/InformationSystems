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
@Table(name = "location")
@AllArgsConstructor
@NoArgsConstructor
public class Location implements Owned {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "owner_id")
    private AppUser owner;

    @Column(name = "x", nullable = false)
    @NotNull
    private int x;

    @Column(name = "y", nullable = false)
    @NotNull
    private float y;

    @Column(name = "z", nullable = false)
    @NotNull
    private Double z;

    @OneToMany(mappedBy = "town", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Address> correspondingTowns = new ArrayList<>();

}
