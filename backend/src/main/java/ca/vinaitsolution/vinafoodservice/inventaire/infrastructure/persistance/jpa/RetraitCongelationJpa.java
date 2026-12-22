package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Entité JPA de {@code inventaire.retrait_congelation} (ADR 0133, 0189), en ajout seul : {@code @Immutable}, écrite par
 * {@code persist}. Conversion : {@code InventairePersistanceMappeur}.
 */
@Entity
@Immutable
@Table(schema = "inventaire", name = "retrait_congelation")
@IdClass(RetraitCongelationJpa.Cle.class)
public class RetraitCongelationJpa {

    @Id
    private UUID locataireId;

    @Id
    private UUID id;

    private UUID congelationId;

    private BigDecimal quantite;

    private String auteur;

    private Instant retireLe;

    /** Clé composée : tenant et identifiant. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Auteur et instant du retrait. */
    public record Acte(String auteur, Instant le) {
    }

    protected RetraitCongelationJpa() {
    }

    public RetraitCongelationJpa(Cle cle, UUID congelationId, BigDecimal quantite, Acte acte) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.congelationId = congelationId;
        this.quantite = quantite;
        this.auteur = acte.auteur();
        this.retireLe = acte.le();
    }
}
