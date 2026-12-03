package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

/** Entité JPA de {@code identite.compte_local} : un compte au plus par utilisateur (ADR 0039). */
@Entity
@Table(schema = "identite", name = "compte_local")
public class CompteLocalJpa {

    @Id
    @Column(name = "utilisateur_id")
    private UUID utilisateurId;
    @Column(name = "locataire_id", nullable = false, updatable = false)
    private UUID locataireId;
    @Column(name = "courriel", nullable = false)
    private String courriel;
    @Column(name = "empreinte_mot_de_passe")
    private String empreinte;
    @Column(name = "generation", nullable = false)
    private int generation;
    @Column(name = "echecs_consecutifs", nullable = false)
    private int echecs;
    @Column(name = "essai_permis_le")
    private Instant essaiPermisLe;
    /** Dernière écriture du compte (R8, VM-02b), horodatée par Hibernate à chaque insertion ou mise à jour. */
    @UpdateTimestamp
    @Column(name = "modifie_le", nullable = false)
    private Instant modifieLe;

    protected CompteLocalJpa() {
    }

    /** Identité du compte (tenant, utilisateur, adresse) ; l'état est posé par {@link #etat}. */
    public CompteLocalJpa(UUID locataireId, UUID utilisateurId, String courriel) {
        this.locataireId = locataireId;
        this.utilisateurId = utilisateurId;
        this.courriel = courriel;
    }

    public CompteLocalJpa etat(String nouvelleEmpreinte, int nouvelleGeneration, int nouveauxEchecs, Instant finVerrouillage) {
        this.empreinte = nouvelleEmpreinte;
        this.generation = nouvelleGeneration;
        this.echecs = nouveauxEchecs;
        this.essaiPermisLe = finVerrouillage;
        return this;
    }

    public UUID utilisateurId() {
        return utilisateurId;
    }

    public UUID locataireId() {
        return locataireId;
    }

    public String courriel() {
        return courriel;
    }

    public String empreinte() {
        return empreinte;
    }

    public int generation() {
        return generation;
    }

    public int echecs() {
        return echecs;
    }

    public Instant essaiPermisLe() {
        return essaiPermisLe;
    }
}
