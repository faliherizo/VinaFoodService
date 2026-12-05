package ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.recette.application.port.PorteeRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.LireParametresNutritionRequete;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.ParametresNutritionVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.ParametresNutrition;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.RecetteHorsPortee;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.ParametresNutritionRepository;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PermissionRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.UniteId;

/** Unité « gramme » du tenant, ou aucune à la version 0 (VF-05b, CA-1). */
public class LireParametresNutritionGestionnaire {

    private final ParametresNutritionRepository parametres;
    private final PorteeRecette portee;

    public LireParametresNutritionGestionnaire(ParametresNutritionRepository parametres, PorteeRecette portee) {
        this.parametres = parametres;
        this.portee = portee;
    }

    /** @throws RecetteHorsPortee sans {@code recette.lire} */
    @ReferentielBorne
    public ParametresNutritionVue traiter(LireParametresNutritionRequete requete) {
        if (!portee.estOuverte(PermissionRecette.LIRE)) {
            throw new RecetteHorsPortee();
        }
        ParametresNutrition lus = parametres.charger(requete.locataire()).orElseGet(() -> ParametresNutrition.parDefaut(requete.locataire()));
        return new ParametresNutritionVue(lus.uniteMasse().map(UniteId::valeur), lus.revision().version().numero());
    }
}
