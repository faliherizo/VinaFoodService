package ca.vinaitsolution.vinafoodservice.notification.application.port;

import ca.vinaitsolution.vinafoodservice.notification.application.vue.CourrielVue;

/** Rédaction du courriel d'un type de notification (MT-08 a, règle 3) : textes traduits, lien absolu vers la vue, rien d'autre. */
public interface RedactionNotification {

    CourrielVue rediger(String type, String chemin, String destinataire);
}
