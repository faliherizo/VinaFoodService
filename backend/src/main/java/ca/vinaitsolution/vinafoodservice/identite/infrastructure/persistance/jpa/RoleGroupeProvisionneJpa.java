package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.UUID;

/** Entité JPA de {@code identite.role_groupe_provisionne} (ADR 0111) : un rôle lié au groupe. Jamais chargée ; seuls ses identifiants sont lus. */
@Entity
@Table(schema = "identite", name = "role_groupe_provisionne")
@IdClass(RoleGroupeProvisionneJpa.Cle.class)
public class RoleGroupeProvisionneJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "groupe_id")
    private UUID groupeId;

    @Id
    @Column(name = "role_id")
    private UUID roleId;

    protected RoleGroupeProvisionneJpa() {
    }

    /** Clé de {@code identite.role_groupe_provisionne}. */
    public record Cle(UUID locataireId, UUID groupeId, UUID roleId) implements Serializable {
    }
}
