package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

/**
 * Entité JPA de {@code identite.groupe_provisionne} : sa description seulement (ADR 0009, ADR 0111). Membres et rôles liés vivent
 * dans leurs tables de liaison, écrites par écart : un groupe de 10 000 membres n'est jamais chargé comme collection.
 */
@Entity
@Table(schema = "identite", name = "groupe_provisionne")
public class GroupeProvisionneJpa {

    @Id
    private UUID id;

    @Column(name = "locataire_id", nullable = false, updatable = false)
    private UUID locataireId;

    @Column(name = "nom", nullable = false)
    private String nom;

    @Column(name = "identifiant_externe")
    private String identifiantExterne;

    protected GroupeProvisionneJpa() {
    }

    public GroupeProvisionneJpa(UUID locataireId, UUID id, String nom, String identifiantExterne) {
        this.locataireId = locataireId;
        this.id = id;
        this.nom = nom;
        this.identifiantExterne = identifiantExterne;
    }

    public void decrire(String nouveauNom, String nouvelIdentifiantExterne) {
        this.nom = nouveauNom;
        this.identifiantExterne = nouvelIdentifiantExterne;
    }

    public UUID id() {
        return id;
    }

    public String nom() {
        return nom;
    }

    public String identifiantExterne() {
        return identifiantExterne;
    }
}
