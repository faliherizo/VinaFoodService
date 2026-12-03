package ca.vinaitsolution.vinafoodservice.identite.application.validator;

import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.CreerRoleCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.port.PermissionsConnues;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeRole;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.DefinitionRole;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomRole;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PermissionsRole;

import java.util.Optional;

/** Champs du rôle et permissions connues du logiciel (MT-07, CA-6), toutes les erreurs en une fois. */
public class CreerRoleValidator {

    static final String PERMISSION_INCONNUE = "identite.role.permission-inconnue";

    private final PermissionsConnues permissions;

    public CreerRoleValidator(PermissionsConnues permissions) {
        this.permissions = permissions;
    }

    public RoleValidee valider(CreerRoleCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<CodeRole> code = erreurs.champ(() -> new CodeRole(commande.code()));
        Optional<NomRole> nom = erreurs.champ(() -> new NomRole(commande.nom()));
        Optional<PermissionsRole> accordees = erreurs.champ(() -> new PermissionsRole(commande.permissions()));
        accordees.filter(role -> !permissions.connues().containsAll(role.codes()))
                .ifPresent(role -> erreurs.ajouter("permissions", PERMISSION_INCONNUE));
        erreurs.verifier();
        return new RoleValidee(new DefinitionRole(code.orElseThrow(), nom.orElseThrow()), accordees.orElseThrow());
    }

    /** Rôle valide, prêt à créer. */
    public record RoleValidee(DefinitionRole definition, PermissionsRole permissions) {
    }

}
