package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Entité JPA de {@code inventaire.congelation} (ADR 0133, 0189), en ajout seul : {@code @Immutable}, écrite par {@code persist} et relue
 * par sa clé ; ce qui reste au congélateur se calcule à la lecture (lot congelé, ou quantité moins retraits). Conversion :
 * {@code InventairePersistanceMappeur}.
 */
@Entity
@Immutable
@Table(schema = "inventaire", name = "congelation")
@IdClass(CongelationJpa.Cle.class)
public class CongelationJpa {

    @Id
    private UUID locataireId;

    @Id
    private UUID id;

    private UUID siteId;

    private String typeProduit;

    private String nomProduit;

    private UUID denreeId;

    private UUID lotId;

    private UUID surplusId;

    private BigDecimal quantite;

    private UUID uniteId;

    private LocalDate congeleLe;

    private UUID dureeId;

    private String dureeCode;

    private UUID lieuId;

    private String nomLieu;

    private String precisionEmplacement;

    private LocalDate utiliserAuPlusTard;

    private String auteur;

    private Instant enregistreLe;

    /** Clé composée : tenant et identifiant. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Site, emplacement, auteur et instant de l'inscription. */
    public record Ecriture(UUID siteId, Emplacement emplacement, String auteur, Instant le) {
    }

    /** Lieu, son nom et la précision facultative. */
    public record Emplacement(UUID lieuId, String nomLieu, String precision) {
    }

    /** Type et nom du produit ; denrée, lot et surplus facultatifs. */
    public record Produit(String type, String nom, UUID denreeId, UUID lotId, UUID surplusId) {
    }

    /** Quantité et unité facultative, jour de congélation, durée choisie et date limite d'utilisation. */
    public record Conservation(BigDecimal quantite, UUID uniteId, LocalDate congeleLe, UUID dureeId, String dureeCode,
                               LocalDate utiliserAuPlusTard) {
    }

    protected CongelationJpa() {
    }

    public CongelationJpa(Cle cle, Ecriture ecriture, Produit produit, Conservation conservation) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.siteId = ecriture.siteId();
        this.lieuId = ecriture.emplacement().lieuId();
        this.nomLieu = ecriture.emplacement().nomLieu();
        this.precisionEmplacement = ecriture.emplacement().precision();
        this.auteur = ecriture.auteur();
        this.enregistreLe = ecriture.le();
        this.typeProduit = produit.type();
        this.nomProduit = produit.nom();
        this.denreeId = produit.denreeId();
        this.lotId = produit.lotId();
        this.surplusId = produit.surplusId();
        this.quantite = conservation.quantite();
        this.uniteId = conservation.uniteId();
        this.congeleLe = conservation.congeleLe();
        this.dureeId = conservation.dureeId();
        this.dureeCode = conservation.dureeCode();
        this.utiliserAuPlusTard = conservation.utiliserAuPlusTard();
    }

    public Cle cle() {
        return new Cle(locataireId, id);
    }

    public Ecriture ecriture() {
        return new Ecriture(siteId, new Emplacement(lieuId, nomLieu, precisionEmplacement), auteur, enregistreLe);
    }

    public Produit produit() {
        return new Produit(typeProduit, nomProduit, denreeId, lotId, surplusId);
    }

    public Conservation conservation() {
        return new Conservation(quantite, uniteId, congeleLe, dureeId, dureeCode, utiliserAuPlusTard);
    }
}
