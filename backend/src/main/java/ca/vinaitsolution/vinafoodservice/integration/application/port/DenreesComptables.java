package ca.vinaitsolution.vinafoodservice.integration.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.DenreeDesigneeVue;

/** Denrées du tenant que désigne un article comptable (servi par le catalogue, VF-41) : retirées comprises. */
public interface DenreesComptables {

    boolean existe(LocataireId locataire, DenreeDesigneeVue denree);
}
