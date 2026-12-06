package ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Entité JPA de {@code integration.avis_livraison}, en ajout seul : lignes annoncées en JSON (au plus 500, 256 Kio). */
@Entity
@Table(schema = "integration", name = "avis_livraison")
@IdClass(EnvoiBonJpa.Cle.class)
public class AvisLivraisonJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Column(name = "fournisseur_id", nullable = false, updatable = false)
    private UUID fournisseurId;

    @Column(nullable = false, updatable = false)
    private String numero;

    @Column(name = "commande_id", nullable = false, updatable = false)
    private UUID commandeId;

    @Column(name = "numero_commande", nullable = false, updatable = false)
    private String numeroCommande;

    @Column(name = "site_id", nullable = false, updatable = false)
    private UUID siteId;

    @Column(name = "livraison_prevue", updatable = false)
    private LocalDate livraisonPrevue;

    @Column(name = "nombre_lignes", nullable = false, updatable = false)
    private int nombreLignes;

    @Column(nullable = false, updatable = false)
    private String lignes;

    @Column(name = "recu_le", nullable = false, updatable = false)
    private Instant recuLe;

    /** Fournisseur, commande (identifiant et numéro) et site. */
    public record Rattachement(UUID fournisseurId, UUID commandeId, String numeroCommande, UUID siteId) {
    }

    /** Numéro, livraison prévue ({@code null} : absente), nombre de lignes et lignes en JSON. */
    public record Contenu(String numero, LocalDate livraisonPrevue, int nombreLignes, String lignes) {
    }

    protected AvisLivraisonJpa() {
    }


    public EnvoiBonJpa.Cle cle() {
        return new EnvoiBonJpa.Cle(locataireId, id);
    }

    public Rattachement rattachement() {
        return new Rattachement(fournisseurId, commandeId, numeroCommande, siteId);
    }

    public Contenu contenu() {
        return new Contenu(numero, livraisonPrevue, nombreLignes, lignes);
    }

    public Instant recuLe() {
        return recuLe;
    }
}
