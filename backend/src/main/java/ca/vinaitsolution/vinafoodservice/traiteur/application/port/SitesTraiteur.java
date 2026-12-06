package ca.vinaitsolution.vinafoodservice.traiteur.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.SiteTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.SiteId;

import java.util.List;
import java.util.Optional;

/** Sites du tenant vus du service de traiteur (couche anticorruption vers le module organisation). */
public interface SitesTraiteur {

    /** Vide pour un site inconnu ou d'un autre tenant ; un site fermé est rendu, non ouvert. */
    Optional<SiteTraiteurVue> site(LocataireId locataire, SiteId site);

    /** Sites du tenant (référentiel borné à 200). */
    @ReferentielBorne
    List<SiteTraiteurVue> sites(LocataireId locataire);
}
