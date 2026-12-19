package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

/** Entité JPA de {@code traiteur.demande} (ADR 0009), en lecture : l'écriture est conditionnelle sur la version (ADR 0040). */
@Entity
@Table(schema = "traiteur", name = "demande")
public class DemandeTraiteurJpa {

    @Id
    private UUID id;

    private UUID locataireId;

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
