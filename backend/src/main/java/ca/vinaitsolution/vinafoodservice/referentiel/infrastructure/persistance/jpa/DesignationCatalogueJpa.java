package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.UUID;

/** Entité JPA de {@code referentiel.designation_catalogue} : clé (tenant, rôle). */
@Entity
@Table(schema = "referentiel", name = "designation_catalogue")
@IdClass(DesignationCatalogueJpa.Cle.class)
public class DesignationCatalogueJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private String role;

    @Column(name = "catalogue_id", nullable = false)
    private UUID catalogueId;

    /** Clé composée. */
    public record Cle(UUID locataireId, String role) implements Serializable {
    }

    protected DesignationCatalogueJpa() {
    }

    public DesignationCatalogueJpa(UUID locataireId, String role, UUID catalogueId) {
        this.locataireId = locataireId;
        this.role = role;
        this.catalogueId = catalogueId;
    }

    public UUID catalogueId() {
        return catalogueId;
    }
}
