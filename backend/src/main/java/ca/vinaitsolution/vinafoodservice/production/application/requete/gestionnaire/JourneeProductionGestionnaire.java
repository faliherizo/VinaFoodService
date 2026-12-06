package ca.vinaitsolution.vinafoodservice.production.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.production.application.port.JourneeLecture;
import ca.vinaitsolution.vinafoodservice.production.application.port.ParametresProductionLecture;
import ca.vinaitsolution.vinafoodservice.production.application.requete.JourneeProductionRequete;
import ca.vinaitsolution.vinafoodservice.production.application.service.SiteLisible;
import ca.vinaitsolution.vinafoodservice.production.application.vue.JourneeProductionVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.ParametresProductionVue;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.ParametresProduction;

/** Productions d'un site pour un jour (« Ma journée »), avec le seuil d'écart du tenant. */
public class JourneeProductionGestionnaire {

    private final JourneeLecture journee;
    private final ParametresProductionLecture parametres;
    private final SiteLisible site;

    public JourneeProductionGestionnaire(JourneeLecture journee, ParametresProductionLecture parametres, SiteLisible site) {
        this.journee = journee;
        this.parametres = parametres;
        this.site = site;
    }

    @LectureComposeeBornee(borne = "un site, un jour : au plus 1 000 productions ; une ligne de paramètres")
    public JourneeProductionVue traiter(JourneeProductionRequete requete) {
        site.verifier(requete.locataire(), requete.site());
        int seuil = parametres.parametres(requete.locataire()).map(ParametresProductionVue::seuilEcartPourcentage)
                .orElseGet(() -> ParametresProduction.parDefaut(requete.locataire()).reglage().seuil().pourcentage());
        return new JourneeProductionVue(requete.site().valeur(), requete.jour(), seuil,
                journee.productions(requete.locataire(), requete.site(), requete.jour()));
    }
}
