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
 * Entité JPA de {@code inventaire.imputation_lot} (ADR 0132, 0189), en ajout seul : {@code @Immutable}, écrite par {@code persist}.
 * Son identifiant technique vient du générateur injecté (la valeur par défaut de la colonne reste au schéma) ; aucune lecture ne le
 * désigne. Conversion : {@code InventairePersistanceMappeur}.
 */
@Entity
@Immutable
@Table(schema = "inventaire", name = "imputation_lot")
@IdClass(ImputationLotJpa.Cle.class)
public class ImputationLotJpa {

    @Id
    private UUID locataireId;

    @Id
    private UUID id;

    private UUID lotId;

    private BigDecimal quantite;

    private String raison;

    private UUID mouvementId;

    private String auteur;

    private Instant survenuLe;

    /** Clé composée : tenant et identifiant. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Lot imputé, quantité signée, raison et mouvement facultatif. */
    public record Imputation(UUID lotId, BigDecimal quantite, String raison, UUID mouvementId) {
    }

    /** Auteur et instant de l'imputation. */
    public record Acte(String auteur, Instant le) {
    }

    protected ImputationLotJpa() {
    }

    public ImputationLotJpa(Cle cle, Imputation imputation, Acte acte) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.lotId = imputation.lotId();
        this.quantite = imputation.quantite();
        this.raison = imputation.raison();
        this.mouvementId = imputation.mouvementId();
        this.auteur = acte.auteur();
        this.survenuLe = acte.le();
    }
}
