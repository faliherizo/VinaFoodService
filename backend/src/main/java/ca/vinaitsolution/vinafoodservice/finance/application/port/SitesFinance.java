package ca.vinaitsolution.vinafoodservice.finance.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.SiteFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.util.List;
import java.util.Optional;

/** Couche anticorruption vers les sites du module organisation : aucun de ses types ne traverse la frontière. */
public interface SitesFinance {

    /** Vide si le site n'existe pas dans le tenant. */
    Optional<SiteFinanceVue> site(LocataireId locataire, SiteId site);

    /** Sites du tenant, par code (au plus 200). */
    @ReferentielBorne
    List<SiteFinanceVue> sites(LocataireId locataire);
}
