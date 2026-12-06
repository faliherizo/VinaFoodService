package ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Entité JPA de {@code integration.envoi_comptable} (VF-27) : objet figé, suivi modifiable (droits SQL par colonne). */
@Entity
@Table(schema = "integration", name = "envoi_comptable")
@IdClass(EnvoiComptableJpa.Cle.class)
public class EnvoiComptableJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Column(nullable = false, updatable = false)
    private String type;

    @Column(name = "fait_id", nullable = false, updatable = false)
    private UUID faitId;

    @Column(nullable = false, updatable = false)
    private String reference;

    @Column(name = "site_id", nullable = false, updatable = false)
    private UUID siteId;

    @Column(name = "fournisseur_id", nullable = false, updatable = false)
    private UUID fournisseurId;

    @Column(name = "date_effet", nullable = false, updatable = false)
    private LocalDate dateEffet;

    @Column(nullable = false, updatable = false)
    private BigDecimal montant;

    @Column(nullable = false, updatable = false)
    private String devise;

    @Column(name = "programme_le", nullable = false, updatable = false)
    private Instant programmeLe;

    @Column(nullable = false)
    private String etat;

    @Column(nullable = false)
    private int essais;

    @Column(name = "prochain_essai")
    private Instant prochainEssai;

    @Column(name = "dernier_code")
    private String dernierCode;

    @Column(name = "envoye_le")
    private Instant envoyeLe;

    /** Clé composée : tenant et identifiant. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Nature, fait, référence, site, fournisseur, date, montant, devise et programmation, figés. */
    public record Objet(String type, UUID faitId, String reference, UUID siteId, UUID fournisseurId, LocalDate dateEffet,
                        BigDecimal montant, String devise, Instant programmeLe) {
    }

    /** État, essais, prochain essai, dernier code et accusé ({@code null} : absent). */
    public record Suivi(String etat, int essais, Instant prochainEssai, String dernierCode, Instant envoyeLe) {
    }

    protected EnvoiComptableJpa() {
    }

    public final void suivre(Suivi suivi) {
        this.etat = suivi.etat();
        this.essais = suivi.essais();
        this.prochainEssai = suivi.prochainEssai();
        this.dernierCode = suivi.dernierCode();
        this.envoyeLe = suivi.envoyeLe();
    }

    public Cle cle() {
        return new Cle(locataireId, id);
    }

    public Objet objet() {
        return new Objet(type, faitId, reference, siteId, fournisseurId, dateEffet, montant, devise, programmeLe);
    }

    public Suivi suivi() {
        return new Suivi(etat, essais, prochainEssai, dernierCode, envoyeLe);
    }
}
