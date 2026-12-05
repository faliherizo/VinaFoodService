package ca.vinaitsolution.vinafoodservice.cout.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.cout.application.requete.ListerBornesRequete;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.BornesIntervalleVue;
import ca.vinaitsolution.vinafoodservice.cout.application.port.BornesLecture;

import java.util.List;

/**
 * Bornes d'intervalle des types de plat bornés du tenant (VF-06, CA-8), une par type de plat, triées par identifiant de type ; un
 * type jamais borné est absent (version 0). Lecture ouverte à toute portée de {@code cout.lire} : les bornes valent pour tous les
 * sites.
 */
public class ListerBornesGestionnaire {

    private final BornesLecture bornes;

    public ListerBornesGestionnaire(BornesLecture bornes) {
        this.bornes = bornes;
    }

    @ReferentielBorne
    public List<BornesIntervalleVue> traiter(ListerBornesRequete requete) {
        return bornes.toutes(requete.locataire());
    }
}
