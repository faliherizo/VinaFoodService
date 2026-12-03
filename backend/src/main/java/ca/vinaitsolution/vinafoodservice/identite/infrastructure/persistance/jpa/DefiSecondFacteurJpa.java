package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Entité JPA de {@code identite.defi_second_facteur} (ADR 0045) : défi conservé par son empreinte. */
@Entity
@Table(schema = "identite", name = "defi_second_facteur")
public class DefiSecondFacteurJpa {

    @Id
    @Column(name = "empreinte", nullable = false)
    private String empreinte;
    @Column(name = "locataire_id", nullable = false)
    private UUID locataireId;
    @Column(name = "utilisateur_id", nullable = false)
    private UUID utilisateurId;
    @Column(name = "methode", nullable = false)
    private String methode;
    @Column(name = "generation", nullable = false)
    private int generation;
    @Column(name = "expire_le", nullable = false)
    private Instant expireLe;
    @Column(name = "essais", nullable = false)
    private int essais;

    protected DefiSecondFacteurJpa() {
    }

    /** Colonnes de la ligne, dans l'ordre de la table. */
    public record Valeurs(String empreinte, UUID locataireId, UUID utilisateurId, String methode, int generation, Instant expireLe, int essais) {
    }

    public DefiSecondFacteurJpa(Valeurs valeurs) {
        this.empreinte = valeurs.empreinte();
        this.locataireId = valeurs.locataireId();
        this.utilisateurId = valeurs.utilisateurId();
        this.methode = valeurs.methode();
        this.generation = valeurs.generation();
        this.expireLe = valeurs.expireLe();
        this.essais = valeurs.essais();
    }

    public String empreinte() {
        return empreinte;
    }

    public UUID locataireId() {
        return locataireId;
    }

    public UUID utilisateurId() {
        return utilisateurId;
    }

    public String methode() {
        return methode;
    }

    public int generation() {
        return generation;
    }

    public Instant expireLe() {
        return expireLe;
    }

    public int essais() {
        return essais;
    }
}
