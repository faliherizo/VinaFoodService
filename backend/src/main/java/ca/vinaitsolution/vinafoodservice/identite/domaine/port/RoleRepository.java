package ca.vinaitsolution.vinafoodservice.identite.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Role;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.RoleId;

import java.util.Optional;

public interface RoleRepository {

    /** @throws ca.vinaitsolution.vinafoodservice.identite.domaine.exception.CodeRoleDejaUtilise si le code est pris dans le tenant */
    void ajouter(Role role);

    Optional<Role> charger(LocataireId locataire, RoleId id);
}
