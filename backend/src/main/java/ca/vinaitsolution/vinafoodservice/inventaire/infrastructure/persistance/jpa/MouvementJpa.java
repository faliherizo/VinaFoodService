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
 * Entité JPA de {@code inventaire.mouvement} (ADR 0009, 0123, 0189) : le journal est en ajout seul — {@code @Immutable}, écrit par
 * {@code persist}, jamais modifié ni supprimé (le rôle applicatif n'a que {@code SELECT, INSERT}). Lu par projections HQL ; la
 * conversion depuis le domaine est celle d'{@code InventairePersistanceMappeur}.
 */
@Entity
@Immutable
@Table(schema = "inventaire", name = "mouvement")
@IdClass(MouvementJpa.Cle.class)
public class MouvementJpa {

    @Id
    private UUID locataireId;

    @Id
    private UUID id;

    private UUID siteId;

    private UUID denreeId;

    private String nature;

    private BigDecimal quantite;

    private UUID uniteId;

    private BigDecimal coutUnitaire;

    private BigDecimal valeur;

    private UUID motifId;

    private String commentaire;

    private String origineType;

    private UUID origineId;

    private String auteur;

    private Instant survenuLe;

    /** Clé composée : tenant et identifiant. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Site, denrée, nature, quantité signée dans l'unité principale, coût et valeur figés (ADR 0103, 0124). */
    public record Ligne(UUID siteId, UUID denreeId, String nature, BigDecimal quantite, UUID uniteId, Valorisation valorisation) {
    }

    /** Coût unitaire et valeur figés à l'écriture. */
    public record Valorisation(BigDecimal coutUnitaire, BigDecimal valeur) {
    }

    /** Motif, commentaire et origine, chacun facultatif. */
    public record Justification(UUID motifId, String commentaire, String origineType, UUID origineId) {
    }

    /** Auteur et instant du mouvement. */
    public record Acte(String auteur, Instant le) {
    }

    protected MouvementJpa() {
    }

    public MouvementJpa(Cle cle, Ligne ligne, Justification justification, Acte acte) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.siteId = ligne.siteId();
        this.denreeId = ligne.denreeId();
        this.nature = ligne.nature();
        this.quantite = ligne.quantite();
        this.uniteId = ligne.uniteId();
        this.coutUnitaire = ligne.valorisation().coutUnitaire();
        this.valeur = ligne.valorisation().valeur();
        this.motifId = justification.motifId();
        this.commentaire = justification.commentaire();
        this.origineType = justification.origineType();
        this.origineId = justification.origineId();
        this.auteur = acte.auteur();
        this.survenuLe = acte.le();
    }
}
