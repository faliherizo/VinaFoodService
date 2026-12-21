package ca.vinaitsolution.vinafoodservice.notification.application.port;

import ca.vinaitsolution.vinafoodservice.notification.application.vue.CourrielVue;

import java.util.Optional;

/** Rédaction du courriel d'un type de notification (MT-08 a, règle 3) : textes traduits, lien absolu vers la vue, rien d'autre. */
public interface RedactionNotification {

    /** Courriel bilingue (fr-CA puis en-CA). */
    CourrielVue rediger(String type, String chemin, String destinataire);

    /**
     * Courriel dans la langue choisie par le destinataire (étiquette BCP 47, VF-59) ; sans langue, bilingue. Une rédaction qui ne
     * connaît qu'une forme rend la forme bilingue.
     */
    default CourrielVue rediger(String type, String chemin, String destinataire, Optional<String> langue) {
        return rediger(type, chemin, destinataire);
    }
}
