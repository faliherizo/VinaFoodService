package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.organisation.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.SitesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.SiteInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.InstallationVue;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/** Couche anticorruption vers le port publié du module organisation : aucun de ses types ne traverse la frontière. */
@Component
public class SitesInventaireAdaptateur implements SitesInventaire {

    private final RepertoireInstallations installations;

    public SitesInventaireAdaptateur(RepertoireInstallations installations) {
        this.installations = installations;
    }

    @Override
    public Optional<SiteInventaireVue> site(LocataireId locataire, SiteId site) {
        return installations.installation(locataire, site.valeur().toString()).map(SitesInventaireAdaptateur::vue);
    }

    @Override
    @ReferentielBorne
    public List<SiteInventaireVue> sites(LocataireId locataire) {
        return installations.installations(locataire).stream().map(SitesInventaireAdaptateur::vue).toList();
    }

    private static SiteInventaireVue vue(InstallationVue installation) {
        return new SiteInventaireVue(installation.id(), installation.code(), installation.nom(), installation.implantation().fuseau());
    }
}
