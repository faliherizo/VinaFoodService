package ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/** Entité JPA de {@code integration.envoi_bon} : destination figée, suivi modifiable (droits SQL par colonne). */
@Entity
@Table(schema = "integration", name = "envoi_bon")
@IdClass(EnvoiBonJpa.Cle.class)
public class EnvoiBonJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Column(name = "fournisseur_id", nullable = false, updatable = false)
    private UUID fournisseurId;

    @Column(name = "commande_id", nullable = false, updatable = false)
    private UUID commandeId;

    @Column(name = "numero_commande", nullable = false, updatable = false)
    private String numeroCommande;

    @Column(nullable = false, updatable = false)
    private String contenu;

    /** Numéro d'avenant du bon envoyé (0 : bon d'origine ; VF-92). */
    @Column(nullable = false, updatable = false)
    private int avenant;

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

    /** Fournisseur, commande, numéro, contenu et instant de programmation, figés. */
    public record Destination(UUID fournisseurId, UUID commandeId, String numeroCommande, String contenu, Instant programmeLe) {
    }

    /** État, essais, prochain essai, dernier code et accusé ({@code null} : absent). */
    public record Suivi(String etat, int essais, Instant prochainEssai, String dernierCode, Instant envoyeLe) {
    }

    protected EnvoiBonJpa() {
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

    public int avenant() {
        return avenant;
    }

    public Destination destination() {
        return new Destination(fournisseurId, commandeId, numeroCommande, contenu, programmeLe);
    }

    public Suivi suivi() {
        return new Suivi(etat, essais, prochainEssai, dernierCode, envoyeLe);
    }
}
