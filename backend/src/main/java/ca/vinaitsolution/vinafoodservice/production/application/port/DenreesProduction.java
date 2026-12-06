package ca.vinaitsolution.vinafoodservice.production.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.application.vue.DenreeProductionVue;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.DenreeId;

import java.util.List;
import java.util.Optional;

/** Denrées du catalogue vues de la production (couche anticorruption vers catalogue) : nom et unité principale. */
public interface DenreesProduction {

    /** Denrées actives dont le nom ou le code contient le texte, par nom ; au plus 20. */
    @ReferentielBorne
    List<DenreeProductionVue> rechercher(LocataireId locataire, String texte);

    /** La denrée, active ou retirée ; vide si elle est inconnue ou d'un autre tenant. */
    Optional<DenreeProductionVue> denree(LocataireId locataire, DenreeId denree);
}
