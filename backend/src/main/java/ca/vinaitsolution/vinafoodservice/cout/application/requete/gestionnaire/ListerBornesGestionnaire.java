package ca.vinaitsolution.vinafoodservice.cout.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.cout.application.requete.ListerBornesRequete;
import ca.vinaitsolution.vinafoodservice.cout.application.port.BornesLecture;
import ca.vinaitsolution.vinafoodservice.cout.application.port.DeviseCout;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.BornesDuTenantVue;

/**
 * Bornes d'intervalle des types de plat bornés du tenant (VF-06, CA-8), une par type de plat, triées par identifiant de type ; un
 * type jamais borné est absent (version 0). Lecture ouverte à toute portée de {@code cout.lire} : les bornes valent pour tous les
 * sites. Les bornes s'expriment dans la devise de tenue du tenant, rendue avec elles (VF-88).
 */
public class ListerBornesGestionnaire {

    private final BornesLecture bornes;
    private final DeviseCout devise;

    public ListerBornesGestionnaire(BornesLecture bornes, DeviseCout devise) {
        this.bornes = bornes;
        this.devise = devise;
    }

    @ReferentielBorne
    public BornesDuTenantVue traiter(ListerBornesRequete requete) {
        return new BornesDuTenantVue(devise.devise(requete.locataire()), bornes.toutes(requete.locataire()));
    }
}
