package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa;

import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.IdentiteExterne;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

/** Entité JPA de {@code identite.identite_externe} (ADR 0009, ADR 0036). */
@Entity
@Table(schema = "identite", name = "identite_externe")
public class IdentiteExterneJpa {

    @Id
    private UUID id;
    @Column(name = "locataire_id", nullable = false, updatable = false)
    private UUID locataireId;
    @Column(name = "utilisateur_id", nullable = false, updatable = false)
    private UUID utilisateurId;
    @Column(nullable = false, updatable = false)
    private String emetteur;
    @Column(name = "sujet_externe", nullable = false, updatable = false)
    private String sujetExterne;

    protected IdentiteExterneJpa() {
    }

    public IdentiteExterneJpa(IdentiteExterne identite) {
        this.id = identite.id().valeur();
        this.locataireId = identite.locataire().valeur();
        this.utilisateurId = identite.utilisateur().valeur();
        this.emetteur = identite.reference().emetteur();
        this.sujetExterne = identite.reference().sujet();
    }

    public UUID id() {
        return id;
    }

    public UUID locataireId() {
        return locataireId;
    }

    public UUID utilisateurId() {
        return utilisateurId;
    }

    public String emetteur() {
        return emetteur;
    }

    public String sujetExterne() {
        return sujetExterne;
    }
}
