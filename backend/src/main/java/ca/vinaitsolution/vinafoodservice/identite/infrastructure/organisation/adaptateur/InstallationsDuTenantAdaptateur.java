package ca.vinaitsolution.vinafoodservice.identite.infrastructure.organisation.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.port.InstallationsDuTenant;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.InstallationVue;
import org.springframework.stereotype.Component;

/** Couche anticorruption vers le port publié du module organisation. */
@Component
public class InstallationsDuTenantAdaptateur implements InstallationsDuTenant {

    private final RepertoireInstallations repertoire;

    public InstallationsDuTenantAdaptateur(RepertoireInstallations repertoire) {
        this.repertoire = repertoire;
    }

    @Override
    public boolean estActive(LocataireId locataire, String installationId) {
        return repertoire.installation(locataire, installationId).map(InstallationVue::estActive).orElse(false);
    }
}
