package ca.vinaitsolution.vinafoodservice.organisation.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.TypeStructureVue;

import java.util.List;

/**
 * Port publié aux autres modules (VF-90) : types de site du tenant, valeurs du catalogue qu'il a désigné pour les sites, retirées
 * comprises ; vide si aucun ne l'est. Ne publie aucun type du domaine de l'organisation.
 */
@FunctionalInterface
public interface TypesSitePublies {

    @ReferentielBorne
    List<TypeStructureVue> typesSite(LocataireId locataire);
}
