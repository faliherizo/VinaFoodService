package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

/**
 * Entité JPA de {@code identite.compte_provisionne} (ADR 0009, ADR 0111). Seul le nom d'utilisateur se met à jour : c'est la seule
 * colonne que le rôle applicatif peut modifier.
 */
@Entity
@Table(schema = "identite", name = "compte_provisionne")
public class CompteProvisionneJpa {

    @Id
    @Column(name = "utilisateur_id")
    private UUID utilisateurId;

    @Column(name = "locataire_id", nullable = false, updatable = false)
    private UUID locataireId;

    @Column(name = "nom_utilisateur", nullable = false)
    private String nomUtilisateur;

    @Column(name = "identifiant_externe", nullable = false, updatable = false)
    private String identifiantExterne;

    protected CompteProvisionneJpa() {
    }

    public CompteProvisionneJpa(UUID locataireId, UUID utilisateurId, String nomUtilisateur, String identifiantExterne) {
        this.locataireId = locataireId;
        this.utilisateurId = utilisateurId;
        this.nomUtilisateur = nomUtilisateur;
        this.identifiantExterne = identifiantExterne;
    }

    public void renommer(String nom) {
        this.nomUtilisateur = nom;
    }

    public String nomUtilisateur() {
        return nomUtilisateur;
    }

    public String identifiantExterne() {
        return identifiantExterne;
    }
}
