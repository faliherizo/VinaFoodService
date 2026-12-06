package ca.vinaitsolution.vinafoodservice.finance.infrastructure.organisation.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.SitesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.SiteFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.InstallationVue;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/** Couche anticorruption vers le port publié des sites du module organisation : aucun de ses types ne traverse la frontière. */
@Component
public class SitesFinanceAdaptateur implements SitesFinance {

    private final RepertoireInstallations installations;

    public SitesFinanceAdaptateur(RepertoireInstallations installations) {
        this.installations = installations;
    }

    @Override
    public Optional<SiteFinanceVue> site(LocataireId locataire, SiteId site) {
        return installations.installation(locataire, site.valeur().toString()).map(SitesFinanceAdaptateur::site);
    }

    @Override
    @ReferentielBorne
    public List<SiteFinanceVue> sites(LocataireId locataire) {
        return installations.installations(locataire).stream().map(SitesFinanceAdaptateur::site).toList();
    }

    private static SiteFinanceVue site(InstallationVue installation) {
        return new SiteFinanceVue(installation.id(), installation.code(), installation.nom(), installation.estActive());
    }
}
