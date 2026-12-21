package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

/** Entité JPA de {@code traiteur.demande} (ADR 0009), écrite sur la version chargée (ADR 0040). */
@Entity
@Table(schema = "traiteur", name = "demande")
@IdClass(DemandeTraiteurJpa.Identifiant.class)
public class DemandeTraiteurJpa {

    @Id
    private UUID locataireId;

    @Id
    private UUID id;

    private UUID siteId;

    private String demandeur;

    private UUID typeTraiteurId;

    private LocalDate jour;

    private LocalTime heure;

    private int personnes;

    private String lieu;

    private String restrictions;

    private String remarques;

    private String etat;

    private String message;

    private BigDecimal coutEstime;

    private Boolean coutPartiel;

    private long version;

    private Instant demandeeLe;

    private String courrielAvis;

    /** Clé composée. */
    public record Identifiant(UUID locataireId, UUID id) implements Serializable {
    }

    protected DemandeTraiteurJpa() {
    }

    /** Identifiants, site et demandeur. */
    public record Cle(UUID id, UUID locataireId, UUID siteId, String demandeur) {
    }

    /** Besoin exprimé. */
    public record Besoin(UUID typeTraiteurId, LocalDate jour, LocalTime heure, int personnes, String lieu, String restrictions,
                         String remarques) {
    }

    /** État, dernier message, coût estimé, version, instant du dépôt et adresse d'avis consentie (ADR 0171). */
    public record Suivi(String etat, String message, BigDecimal coutEstime, Boolean coutPartiel, long version, Instant demandeeLe,
                        String courrielAvis) {
    }

    public DemandeTraiteurJpa(Cle cle, Besoin besoin, Suivi suivi) {
        this.id = cle.id();
        this.locataireId = cle.locataireId();
        this.siteId = cle.siteId();
        this.demandeur = cle.demandeur();
        this.typeTraiteurId = besoin.typeTraiteurId();
        this.jour = besoin.jour();
        this.heure = besoin.heure();
        this.personnes = besoin.personnes();
        this.lieu = besoin.lieu();
        this.restrictions = besoin.restrictions();
        this.remarques = besoin.remarques();
        this.etat = suivi.etat();
        this.message = suivi.message();
        this.coutEstime = suivi.coutEstime();
        this.coutPartiel = suivi.coutPartiel();
        this.version = suivi.version();
        this.demandeeLe = suivi.demandeeLe();
        this.courrielAvis = suivi.courrielAvis();
    }

    public Cle cle() {
        return new Cle(id, locataireId, siteId, demandeur);
    }

    public Besoin besoin() {
        return new Besoin(typeTraiteurId, jour, heure, personnes, lieu, restrictions, remarques);
    }

    public Suivi suivi() {
        return new Suivi(etat, message, coutEstime, coutPartiel, version, demandeeLe, courrielAvis);
    }
}
