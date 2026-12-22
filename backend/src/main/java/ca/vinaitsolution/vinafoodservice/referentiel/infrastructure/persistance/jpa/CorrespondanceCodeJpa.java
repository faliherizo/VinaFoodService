package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Entité JPA de {@code referentiel.correspondance_code} (ADR 0189) : l'index unique partiel (correspondances non fermées) tranche les
 * créations concurrentes ; seule la fin d'effet se modifie, par un {@code update} HQL conditionnel.
 */
@Entity
@Table(schema = "referentiel", name = "correspondance_code")
@IdClass(CatalogueJpa.Cle.class)
public class CorrespondanceCodeJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Column(name = "catalogue_id", nullable = false, updatable = false)
    private UUID catalogueId;

    @Column(name = "systeme_source", nullable = false, updatable = false)
    private String systemeSource;

    @Column(name = "code_source", nullable = false, updatable = false)
    private String codeSource;

    @Column(name = "valeur_catalogue_id", nullable = false, updatable = false)
    private UUID valeurCatalogueId;

    @Column(name = "effet_du", nullable = false, updatable = false)
    private LocalDate effetDu;

    @Column(name = "effet_au")
    private LocalDate effetAu;

    /** Système et code d'origine. */
    public record Origine(String systemeSource, String codeSource) {
    }

    /** Catalogue et valeur cible. */
    public record Cible(UUID catalogueId, UUID valeurCatalogueId) {
    }

    /** Période d'effet ({@code effetAu} nul : en vigueur sans fin). */
    public record Periode(LocalDate effetDu, LocalDate effetAu) {
    }

    protected CorrespondanceCodeJpa() {
    }

    public CorrespondanceCodeJpa(CatalogueJpa.Cle cle, Origine origine, Cible cible, Periode periode) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.systemeSource = origine.systemeSource();
        this.codeSource = origine.codeSource();
        this.catalogueId = cible.catalogueId();
        this.valeurCatalogueId = cible.valeurCatalogueId();
        this.effetDu = periode.effetDu();
        this.effetAu = periode.effetAu();
    }

    public CatalogueJpa.Cle cle() {
        return new CatalogueJpa.Cle(locataireId, id);
    }

    public Origine origine() {
        return new Origine(systemeSource, codeSource);
    }

    public Cible cible() {
        return new Cible(catalogueId, valeurCatalogueId);
    }

    public Periode periode() {
        return new Periode(effetDu, effetAu);
    }
}
