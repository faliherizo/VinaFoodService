package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.organisation.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.SitesTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.SiteTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.SiteId;
import org.springframework.stereotype.Component;

import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

/** Couche anticorruption vers le port publié des sites du module organisation : aucun de ses types ne traverse la frontière. */
@Component
public class SitesTraiteurAdaptateur implements SitesTraiteur {

    private final RepertoireInstallations installations;

    public SitesTraiteurAdaptateur(RepertoireInstallations installations) {
        this.installations = installations;
    }

    @Override
    public Optional<SiteTraiteurVue> site(LocataireId locataire, SiteId site) {
        return installations.installation(locataire, site.valeur().toString()).map(SitesTraiteurAdaptateur::site);
    }

    @Override
    @ReferentielBorne
    public List<SiteTraiteurVue> sites(LocataireId locataire) {
        return installations.installations(locataire).stream().map(SitesTraiteurAdaptateur::site).toList();
    }

    private static SiteTraiteurVue site(InstallationVue installation) {
        return new SiteTraiteurVue(installation.id(), installation.nom(), ZoneId.of(installation.implantation().fuseau()),
                installation.estActive());
    }
}
