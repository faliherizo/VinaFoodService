package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

/** Entité JPA de {@code identite.correspondance_groupe} (EF-31). */
@Entity
@Table(schema = "identite", name = "correspondance_groupe")
public class CorrespondanceGroupeJpa {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;
    @Column(name = "locataire_id", nullable = false)
    private UUID locataireId;
    @Column(name = "groupe", nullable = false)
    private String groupe;
    @Column(name = "role_id", nullable = false)
    private UUID roleId;

    protected CorrespondanceGroupeJpa() {
    }

    public UUID id() {
        return id;
    }

    public UUID locataireId() {
        return locataireId;
    }

    public String groupe() {
        return groupe;
    }

    public UUID roleId() {
        return roleId;
    }
}
