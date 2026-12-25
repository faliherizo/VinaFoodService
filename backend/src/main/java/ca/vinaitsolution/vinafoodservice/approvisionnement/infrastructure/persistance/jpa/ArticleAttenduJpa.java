package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Entité JPA de {@code approvisionnement.article_attendu} (VF-91, ADR 0203), en ajout seul : quantité qu'attend une réception suivante
 * pour une denrée (le reliquat de la précédente, en unité de commande), figée à son commencement.
 */
@Entity
@Table(schema = "approvisionnement", name = "article_attendu")
@IdClass(ArticleAttenduJpa.Cle.class)
public class ArticleAttenduJpa {

    @Id
    private UUID locataireId;

    @Id
    private UUID receptionId;

    @Id
    private UUID denreeId;

    private BigDecimal quantite;

    /** Clé composée : réception et denrée. */
    public record Cle(UUID locataireId, UUID receptionId, UUID denreeId) implements Serializable {
    }

    protected ArticleAttenduJpa() {
    }

    public ArticleAttenduJpa(Cle cle, BigDecimal quantite) {
        this.locataireId = cle.locataireId();
        this.receptionId = cle.receptionId();
        this.denreeId = cle.denreeId();
        this.quantite = quantite;
    }

    public UUID denreeId() {
        return denreeId;
    }

    public BigDecimal quantite() {
        return quantite;
    }
}
