package ca.vinaitsolution.vinafoodservice.inventaire.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.SiteInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

import java.util.List;
import java.util.Optional;

/** Sites du tenant, ouverts ou fermés — anticorruption vers le module organisation. */
public interface SitesInventaire {

    /** Vide pour un site inconnu ou d'un autre tenant. */
    Optional<SiteInventaireVue> site(LocataireId locataire, SiteId site);

    /** Sites du tenant (≤ 200, borne du répertoire des sites). */
    @ReferentielBorne
    List<SiteInventaireVue> sites(LocataireId locataire);
}
