package ca.vinaitsolution.vinafoodservice.notification.application.port;

import ca.vinaitsolution.vinafoodservice.notification.application.vue.CourrielVue;

/** Canal courriel (MT-08 a, règle 4) : SMTP configuré par l'exploitation. */
public interface ExpediteurCourriel {

    /** Issue d'un envoi. */
    enum Resultat {
        ENVOYE,
        ECHEC_PASSAGER,
        CANAL_NON_CONFIGURE
    }

    Resultat expedier(CourrielVue courriel);
}
