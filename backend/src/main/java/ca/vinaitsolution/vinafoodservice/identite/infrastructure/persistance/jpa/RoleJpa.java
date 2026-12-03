package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa;

import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Role;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Entité JPA de {@code identite.role} (ADR 0009). La clé primaire en base reste {@code (locataire_id, id)} ; l'entité est
 * identifiée par {@code id} (UUID unique) et les requêtes dérivées filtrent explicitement {@code locataireId}.
 */
@Entity
@Table(schema = "identite", name = "role")
public class RoleJpa {

    @Id
    private UUID id;

    @Column(name = "locataire_id", nullable = false, updatable = false)
    private UUID locataireId;

    @Column(nullable = false, updatable = false)
    private String code;

    @Column(nullable = false)
    private String nom;

    @ElementCollection
    @CollectionTable(schema = "identite", name = "permission_role", joinColumns = @JoinColumn(name = "role_id"))
    private Set<PermissionRoleJpa> permissions = new HashSet<>();

    protected RoleJpa() {
    }

    /** Entité à persister pour ce rôle du domaine. */
    public RoleJpa(Role role) {
        this.id = role.id().valeur();
        this.locataireId = role.locataire().valeur();
        this.code = role.definition().code().valeur();
        this.nom = role.definition().nom().valeur();
        this.permissions = role.permissions().codes().stream()
                .map(permission -> new PermissionRoleJpa(locataireId, permission)).collect(Collectors.toSet());
    }

    public UUID id() {
        return id;
    }

    public UUID locataireId() {
        return locataireId;
    }

    public String code() {
        return code;
    }

    public String nom() {
        return nom;
    }

    public Set<PermissionRoleJpa> permissions() {
        return permissions;
    }
}
