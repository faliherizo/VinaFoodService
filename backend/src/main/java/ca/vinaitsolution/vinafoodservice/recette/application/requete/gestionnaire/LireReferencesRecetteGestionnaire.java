package ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.recette.application.port.PorteeRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.port.ReferencesRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.LireReferencesRecetteRequete;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.ReferencesRecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.RecetteHorsPortee;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PermissionRecette;

/** Listes de choix du bottin (CA-15) : types de plat, modes de cuisson, ustensiles, unités, allergènes. */
public class LireReferencesRecetteGestionnaire {

    private final ReferencesRecette references;
    private final PorteeRecette portee;

    public LireReferencesRecetteGestionnaire(ReferencesRecette references, PorteeRecette portee) {
        this.references = references;
        this.portee = portee;
    }

    @ReferentielBorne
    public ReferencesRecetteVue traiter(LireReferencesRecetteRequete requete) {
        if (!portee.estOuverte(PermissionRecette.LIRE)) {
            throw new RecetteHorsPortee();
        }
        return new ReferencesRecetteVue(references.valeurs(requete.locataire(), ReferencesRecette.Usage.TYPES_PLAT),
                references.valeurs(requete.locataire(), ReferencesRecette.Usage.MODES_CUISSON),
                references.valeurs(requete.locataire(), ReferencesRecette.Usage.USTENSILES),
                references.valeurs(requete.locataire(), ReferencesRecette.Usage.UNITES),
                references.valeurs(requete.locataire(), ReferencesRecette.Usage.ALLERGENES),
                references.valeurs(requete.locataire(), ReferencesRecette.Usage.CATEGORIES));
    }
}
