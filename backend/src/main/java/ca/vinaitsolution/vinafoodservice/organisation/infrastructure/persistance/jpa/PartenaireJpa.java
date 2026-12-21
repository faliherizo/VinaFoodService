package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.UUID;

/** Entité JPA de {@code organisation.partenaire} (ADR 0009) : un partenaire ne change pas après son inscription. */
@Entity
@Table(schema = "organisation", name = "partenaire")
@IdClass(PartenaireJpa.Cle.class)
public class PartenaireJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Column(nullable = false, updatable = false)
    private String nature;

    @Embedded
    private DescriptionJpa description;

    @Column(name = "numero_externe", updatable = false)
    private String numeroExterne;

    /** Clé composée : tenant et identifiant. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    protected PartenaireJpa() {
    }

    public PartenaireJpa(Cle cle, String nature, DescriptionJpa description, String numeroExterne) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.nature = nature;
        this.description = description;
        this.numeroExterne = numeroExterne;
    }

    public UUID locataireId() {
        return locataireId;
    }

    public UUID id() {
        return id;
    }

    public String nature() {
        return nature;
    }

    public DescriptionJpa description() {
        return description;
    }

    public String numeroExterne() {
        return numeroExterne;
    }
}
