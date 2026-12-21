package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.UUID;

/** Entité JPA de {@code organisation.region} (ADR 0009) : une région ne change pas après sa création. */
@Entity
@Table(schema = "organisation", name = "region")
@IdClass(RegionJpa.Cle.class)
public class RegionJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Embedded
    private DescriptionJpa description;

    /** Clé composée : tenant et identifiant. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    protected RegionJpa() {
    }

    public RegionJpa(Cle cle, DescriptionJpa description) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.description = description;
    }

    public UUID id() {
        return id;
    }

    public DescriptionJpa description() {
        return description;
    }
}
