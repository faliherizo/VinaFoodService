package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Set;

/**
 * Permissions accordées par un rôle : au moins une, jamais une permission de la console plateforme (ADR 0011). Leur existence
 * dans le logiciel est vérifiée par l'application (catalogue déclaré par les modules).
 */
public record PermissionsRole(Set<String> codes) {

    public static final String PREFIXE_PLATEFORME = "plateforme.";
    static final String INVALIDES = "identite.role.permissions-invalides";

    public PermissionsRole {
        if (codes == null || codes.isEmpty() || codes.stream().anyMatch(code -> code == null || code.startsWith(PREFIXE_PLATEFORME))) {
            throw ValidationEchouee.surLeChamp("permissions", INVALIDES);
        }
        codes = Set.copyOf(codes);
    }

    public boolean contient(String permission) {
        return codes.contains(permission);
    }
}
