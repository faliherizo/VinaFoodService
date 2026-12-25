package ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ReferencesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.ReferencesMenuRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ReferencesMenuVue;

/** Types de repas, familles d'aliments, types de plat et types de site du tenant, retirés compris (VF-08, CA-1 ; VF-90). */
public class ReferencesMenuGestionnaire {

    private final ReferencesMenu references;

    public ReferencesMenuGestionnaire(ReferencesMenu references) {
        this.references = references;
    }

    @ReferentielBorne
    public ReferencesMenuVue traiter(ReferencesMenuRequete requete) {
        return new ReferencesMenuVue(references.valeurs(requete.locataire(), ReferencesMenu.Usage.TYPES_REPAS),
                references.valeurs(requete.locataire(), ReferencesMenu.Usage.FAMILLES),
                references.valeurs(requete.locataire(), ReferencesMenu.Usage.TYPES_PLAT),
                references.valeurs(requete.locataire(), ReferencesMenu.Usage.TYPES_SITE));
    }
}
