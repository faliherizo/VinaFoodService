package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

/** Entité JPA de {@code identite.plage_reseau_interne} (EF-33). */
@Entity
@Table(schema = "identite", name = "plage_reseau_interne")
public class PlageReseauInterneJpa {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;
    @Column(name = "locataire_id", nullable = false)
    private UUID locataireId;
    @Column(name = "plage", nullable = false)
    private String plage;
    @Column(name = "libelle", nullable = false)
    private String libelle;

    protected PlageReseauInterneJpa() {
    }

    public UUID id() {
        return id;
    }

    public UUID locataireId() {
        return locataireId;
    }

    public String plage() {
        return plage;
    }

    public String libelle() {
        return libelle;
    }
}
