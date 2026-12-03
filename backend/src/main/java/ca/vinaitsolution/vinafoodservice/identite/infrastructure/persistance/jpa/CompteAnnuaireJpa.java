package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Entité JPA de {@code identite.compte_annuaire} (ADR 0045) : un compte au plus par utilisateur. */
@Entity
@Table(schema = "identite", name = "compte_annuaire")
public class CompteAnnuaireJpa {

    @Id
    @Column(name = "utilisateur_id", nullable = false)
    private UUID utilisateurId;
    @Column(name = "locataire_id", nullable = false)
    private UUID locataireId;
    @Column(name = "generation", nullable = false)
    private int generation;
    @Column(name = "echecs_consecutifs", nullable = false)
    private int echecsConsecutifs;
    @Column(name = "essai_permis_le")
    private Instant essaiPermisLe;
    @Column(name = "derniere_connexion_le")
    private Instant derniereConnexionLe;

    protected CompteAnnuaireJpa() {
    }

    /** Colonnes de la ligne, dans l'ordre de la table. */
    public record Valeurs(UUID utilisateurId, UUID locataireId, int generation, int echecsConsecutifs, Instant essaiPermisLe, Instant derniereConnexionLe) {
    }

    public CompteAnnuaireJpa(Valeurs valeurs) {
        this.utilisateurId = valeurs.utilisateurId();
        this.locataireId = valeurs.locataireId();
        this.generation = valeurs.generation();
        this.echecsConsecutifs = valeurs.echecsConsecutifs();
        this.essaiPermisLe = valeurs.essaiPermisLe();
        this.derniereConnexionLe = valeurs.derniereConnexionLe();
    }

    public UUID utilisateurId() {
        return utilisateurId;
    }

    public UUID locataireId() {
        return locataireId;
    }

    public int generation() {
        return generation;
    }

    public int echecsConsecutifs() {
        return echecsConsecutifs;
    }

    public Instant essaiPermisLe() {
        return essaiPermisLe;
    }

    public Instant derniereConnexionLe() {
        return derniereConnexionLe;
    }
}
