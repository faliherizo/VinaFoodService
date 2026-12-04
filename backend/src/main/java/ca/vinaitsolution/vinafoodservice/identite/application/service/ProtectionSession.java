package ca.vinaitsolution.vinafoodservice.identite.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.vue.PermissionsEffectivesVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.port.PermissionsAdministratives;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ProtectionAdministration;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ProtectionAdministrationRepository;

import java.util.Objects;
import java.util.Set;

/**
 * Applique, à chaque requête, la protection de l'administration du tenant (ENF-10, ADR 0111) : sans preuve de second facteur, la
 * session perd ses permissions administratives et garde les autres. Est administrative ce que le catalogue marque comme tel.
 */
public class ProtectionSession {

    private final ProtectionAdministrationRepository protections;
    private final PermissionsAdministratives catalogue;

    public ProtectionSession(ProtectionAdministrationRepository protections, PermissionsAdministratives catalogue) {
        this.protections = Objects.requireNonNull(protections, "protections");
        this.catalogue = Objects.requireNonNull(catalogue, "catalogue");
    }

    public PermissionsEffectivesVue proteger(LocataireId locataire, PermissionsEffectivesVue permissions, Set<String> preuves) {
        Set<String> administratives = catalogue.administratives();
        if (permissions.toutesPortees().stream().noneMatch(administratives::contains)) {
            return permissions;
        }
        ProtectionAdministration protection = protections.charger(locataire)
                .orElseGet(() -> ProtectionAdministration.parDefaut(locataire));
        return protection.permetAdministration(preuves) ? permissions : permissions.sans(administratives::contains);
    }
}
