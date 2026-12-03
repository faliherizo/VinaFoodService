package ca.vinaitsolution.vinafoodservice.identite.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.DefinitionRole;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PermissionsRole;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.RoleId;

import java.util.Objects;

/** Rôle défini par le tenant : un ensemble nommé de permissions définies par le logiciel (ADR 0007). */
public record Role(RoleId id, LocataireId locataire, DefinitionRole definition, PermissionsRole permissions) {

    public Role {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(definition, "definition");
        Objects.requireNonNull(permissions, "permissions");
    }
}
