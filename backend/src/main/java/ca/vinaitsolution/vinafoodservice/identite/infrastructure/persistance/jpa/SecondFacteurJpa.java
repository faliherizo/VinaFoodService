package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Entité JPA de {@code identite.second_facteur} (ADR 0045) : secret chiffré seulement. */
@Entity
@Table(schema = "identite", name = "second_facteur")
public class SecondFacteurJpa {

    @Id
    @Column(name = "utilisateur_id", nullable = false)
    private UUID utilisateurId;
    @Column(name = "locataire_id", nullable = false)
    private UUID locataireId;
    @Column(name = "secret_chiffre", nullable = false)
    private String secretChiffre;
    @Column(name = "est_actif", nullable = false)
    private boolean estActif;
    @Column(name = "dernier_pas", nullable = false)
    private long dernierPas;
    @Column(name = "echecs_consecutifs", nullable = false)
    private int echecsConsecutifs;
    @Column(name = "essai_permis_le")
    private Instant essaiPermisLe;
    @Column(name = "active_le")
    private Instant activeLe;

    protected SecondFacteurJpa() {
    }

    /** Colonnes de la ligne, dans l'ordre de la table. */
    public record Valeurs(UUID utilisateurId, UUID locataireId, String secretChiffre, boolean estActif, long dernierPas, int echecsConsecutifs, Instant essaiPermisLe, Instant activeLe) {
    }

    public SecondFacteurJpa(Valeurs valeurs) {
        this.utilisateurId = valeurs.utilisateurId();
        this.locataireId = valeurs.locataireId();
        this.secretChiffre = valeurs.secretChiffre();
        this.estActif = valeurs.estActif();
        this.dernierPas = valeurs.dernierPas();
        this.echecsConsecutifs = valeurs.echecsConsecutifs();
        this.essaiPermisLe = valeurs.essaiPermisLe();
        this.activeLe = valeurs.activeLe();
    }

    public UUID utilisateurId() {
        return utilisateurId;
    }

    public UUID locataireId() {
        return locataireId;
    }

    public String secretChiffre() {
        return secretChiffre;
    }

    public boolean estActif() {
        return estActif;
    }

    public long dernierPas() {
        return dernierPas;
    }

    public int echecsConsecutifs() {
        return echecsConsecutifs;
    }

    public Instant essaiPermisLe() {
        return essaiPermisLe;
    }

    public Instant activeLe() {
        return activeLe;
    }
}
