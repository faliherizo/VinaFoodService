package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

/** Entité JPA de {@code pilotage.niveau_critique} (ADR 0009) : niveau critique d'une denrée, d'un site ou de tous. */
@Entity
@Table(schema = "pilotage", name = "niveau_critique")
@IdClass(NiveauCritiqueJpa.Cle.class)
public class NiveauCritiqueJpa {

    @Id
    private UUID locataireId;

    @Id
    private UUID id;

    private UUID denreeId;

    private UUID siteId;

    private BigDecimal quantite;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    protected NiveauCritiqueJpa() {
    }

    /** Site nul : niveau de tous les sites. */
    public NiveauCritiqueJpa(Cle cle, UUID denreeId, UUID siteId, BigDecimal quantite) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.denreeId = denreeId;
        this.siteId = siteId;
        this.quantite = quantite;
    }

    public UUID denreeId() {
        return denreeId;
    }

    public Optional<UUID> siteId() {
        return Optional.ofNullable(siteId);
    }

    public BigDecimal quantite() {
        return quantite;
    }
}
