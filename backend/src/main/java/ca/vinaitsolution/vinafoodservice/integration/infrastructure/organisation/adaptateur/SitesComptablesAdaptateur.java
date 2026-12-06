package ca.vinaitsolution.vinafoodservice.integration.infrastructure.organisation.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.port.SitesComptables;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ObjetInterneVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.RepertoireInstallations;
import org.springframework.stereotype.Component;

import java.util.List;

/** Couche anticorruption vers le répertoire des sites de l'organisation (VF-27) : aucun type du module organisation ne traverse. */
@Component
public class SitesComptablesAdaptateur implements SitesComptables {

    private final RepertoireInstallations installations;

    public SitesComptablesAdaptateur(RepertoireInstallations installations) {
        this.installations = installations;
    }

    @Override
    @ReferentielBorne
    public List<ObjetInterneVue> sites(LocataireId locataire) {
        return installations.installations(locataire).stream().map(site -> new ObjetInterneVue(site.id(), site.code(), site.nom())).toList();
    }
}
