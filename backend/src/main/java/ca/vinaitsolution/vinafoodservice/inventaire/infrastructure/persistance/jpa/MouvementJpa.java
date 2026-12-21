package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/**
 * Entité JPA de {@code inventaire.mouvement} en lecture seule (ADR 0009, VF-64) : les seules colonnes que lit le JPQL. Le journal
 * s'écrit par {@code MouvementRepositoryAdaptateur}, en ajout seul (ADR 0123).
 */
@Entity
@Immutable
@Table(schema = "inventaire", name = "mouvement")
@IdClass(MouvementJpa.Cle.class)
public class MouvementJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Column(name = "site_id", nullable = false)
    private UUID siteId;

    @Column(name = "survenu_le", nullable = false)
    private Instant survenuLe;

    /** Clé composée : tenant et identifiant. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    protected MouvementJpa() {
    }
}
