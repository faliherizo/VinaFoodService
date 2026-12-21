package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.UUID;

/** Entité JPA de {@code organisation.lieu_stockage} (ADR 0009) ; son site est référencé par identifiant, sans association. */
@Entity
@Table(schema = "organisation", name = "lieu_stockage")
@IdClass(LieuStockageJpa.Cle.class)
public class LieuStockageJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Column(name = "installation_id", nullable = false, updatable = false)
    private UUID installationId;

    @Embedded
    private DescriptionJpa description;

    @Column(name = "type_lieu_id")
    private UUID typeLieuId;

    /** Clé composée : tenant et identifiant. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    protected LieuStockageJpa() {
    }

    public LieuStockageJpa(Cle cle, UUID installationId, DescriptionJpa description, UUID typeLieuId) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.installationId = installationId;
        this.description = description;
        this.typeLieuId = typeLieuId;
    }

    public UUID id() {
        return id;
    }

    public UUID installationId() {
        return installationId;
    }

    public DescriptionJpa description() {
        return description;
    }

    public UUID typeLieuId() {
        return typeLieuId;
    }
}
