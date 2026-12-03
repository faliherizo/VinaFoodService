package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.util.Objects;
import java.util.UUID;

/** Ligne de {@code identite.permission_role} (collection d'éléments du rôle) ; {@code locataire_id} porté explicitement. */
@Embeddable
public class PermissionRoleJpa {

    @Column(name = "locataire_id", nullable = false)
    private UUID locataireId;

    @Column(name = "permission", nullable = false)
    private String permission;

    protected PermissionRoleJpa() {
    }

    public PermissionRoleJpa(UUID locataireId, String permission) {
        this.locataireId = locataireId;
        this.permission = permission;
    }

    public String permission() {
        return permission;
    }

    @Override
    public boolean equals(Object autre) {
        return autre instanceof PermissionRoleJpa ligne && Objects.equals(locataireId, ligne.locataireId)
                && Objects.equals(permission, ligne.permission);
    }

    @Override
    public int hashCode() {
        return Objects.hash(locataireId, permission);
    }
}
