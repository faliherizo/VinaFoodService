package ca.vinaitsolution.vinafoodservice.configuration.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.UUID;

/** Rattachement d'un rôle du tenant à un profil du tableau de bord (VF-52) : clé (tenant, rôle), un seul profil par rôle. */
@Entity
@Table(schema = "configuration", name = "profil_tableau_role")
@IdClass(RoleProfilTableauJpa.Cle.class)
public class RoleProfilTableauJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "role_id")
    private UUID roleId;

    @Column(name = "profil_id", nullable = false)
    private UUID profilId;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID roleId) implements Serializable {
    }

    protected RoleProfilTableauJpa() {
    }

    public RoleProfilTableauJpa(Cle cle, UUID profilId) {
        this.locataireId = cle.locataireId();
        this.roleId = cle.roleId();
        this.profilId = profilId;
    }

    public UUID roleId() {
        return roleId;
    }

    public UUID profilId() {
        return profilId;
    }
}
