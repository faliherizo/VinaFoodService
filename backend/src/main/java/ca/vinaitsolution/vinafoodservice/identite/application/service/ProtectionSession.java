package ca.vinaitsolution.vinafoodservice.identite.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.vue.PermissionsEffectivesVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ProtectionAdministration;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ProtectionAdministrationRepository;

import java.util.Objects;
import java.util.Set;

/**
 * Applique, à chaque requête, la protection de l'administration du tenant (ENF-10, ADR 0111) : sans preuve de second facteur, la
 * session perd ses permissions administratives et garde les autres.
 */
public class ProtectionSession {

    private final ProtectionAdministrationRepository protections;

    public ProtectionSession(ProtectionAdministrationRepository protections) {
        this.protections = Objects.requireNonNull(protections, "protections");
    }

    public PermissionsEffectivesVue proteger(LocataireId locataire, PermissionsEffectivesVue permissions, Set<String> preuves) {
        if (permissions.toutesPortees().stream().noneMatch(ProtectionAdministration::estAdministrative)) {
            return permissions;
        }
        ProtectionAdministration protection = protections.charger(locataire)
                .orElseGet(() -> ProtectionAdministration.parDefaut(locataire));
        return permissions.sans(permission -> !protection.permet(permission, preuves));
    }
}
