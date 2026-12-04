package ca.vinaitsolution.vinafoodservice.identite.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ProtectionFonctionsAdministratives;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.PermissionsEffectivesVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.service.ProtectionSession;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Protection de l'administration publiée à la chaîne de sécurité commune (ENF-10, ADR 0111). */
@Component
public class ProtectionFonctionsAdministrativesAdaptateur implements ProtectionFonctionsAdministratives {

    private final ProtectionSession protection;

    public ProtectionFonctionsAdministrativesAdaptateur(ProtectionSession protection) {
        this.protection = protection;
    }

    @Override
    public PermissionsEffectivesVue proteger(LocataireId locataire, PermissionsEffectivesVue permissions, Set<String> preuves) {
        return protection.proteger(locataire, permissions, preuves);
    }
}
