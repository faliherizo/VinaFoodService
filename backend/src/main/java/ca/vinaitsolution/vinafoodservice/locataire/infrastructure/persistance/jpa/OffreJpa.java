package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.util.UUID;

/** Offre du catalogue de la plateforme (ADR 0020) ; plafond nul : aucune limite. */
@Entity
@Table(schema = "plateforme", name = "offre")
public class OffreJpa {

    @Id
    @Column(name = "offre_id")
    private UUID offreId;

    @Column(nullable = false, updatable = false)
    private String code;

    @Column(nullable = false)
    private String nom;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "modules_inclus", nullable = false)
    private String[] modulesInclus;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "modules_optionnels", nullable = false)
    private String[] modulesOptionnels;

    @Column(name = "licences_incluses", nullable = false)
    private int licencesIncluses;

    @Column(name = "plafond_licences")
    private Integer plafondLicences;

    @Column(name = "prix_abonnement", nullable = false)
    private BigDecimal prixAbonnement = BigDecimal.ZERO;

    @Column(name = "prix_licence_sus", nullable = false)
    private BigDecimal prixLicenceSus = BigDecimal.ZERO;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "prix_modules_codes", nullable = false)
    private String[] prixModulesCodes = new String[0];

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "prix_modules_montants", nullable = false)
    private BigDecimal[] prixModulesMontants = new BigDecimal[0];

    protected OffreJpa() {
    }

    public OffreJpa(UUID offreId, Designation designation, Modules modules, Licences licences) {
        this.offreId = offreId;
        this.code = designation.code();
        this.nom = designation.nom();
        this.modulesInclus = modules.inclus().clone();
        this.modulesOptionnels = modules.optionnels().clone();
        this.licencesIncluses = licences.incluses();
        this.plafondLicences = licences.plafond();
    }

    /** Fixe les colonnes du tarif (MT-10 c) ; rend l'enregistrement. */
    public OffreJpa tarifer(Tarif tarif) {
        this.prixAbonnement = tarif.abonnement();
        this.prixLicenceSus = tarif.licenceEnSus();
        this.prixModulesCodes = tarif.codes().clone();
        this.prixModulesMontants = tarif.montants().clone();
        return this;
    }

    public Tarif tarif() {
        return new Tarif(prixAbonnement, prixLicenceSus, prixModulesCodes.clone(), prixModulesMontants.clone());
    }

    public UUID offreId() {
        return offreId;
    }

    public String code() {
        return code;
    }

    public String nom() {
        return nom;
    }

    public Modules modules() {
        return new Modules(modulesInclus.clone(), modulesOptionnels.clone());
    }

    public Licences licences() {
        return new Licences(licencesIncluses, plafondLicences);
    }

    /** Colonnes du code et du nom. */
    public record Designation(String code, String nom) {
    }

    /** Colonnes des modules : codes triés. */
    public record Modules(String[] inclus, String[] optionnels) {
    }

    /** Colonnes du tarif : prix des modules en deux listes de même rang (code, montant). */
    public record Tarif(BigDecimal abonnement, BigDecimal licenceEnSus, String[] codes, BigDecimal[] montants) {
    }

    /** Colonnes des licences : plafond nul si aucune limite. */
    public record Licences(int incluses, Integer plafond) {
    }
}
