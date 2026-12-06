package ca.vinaitsolution.vinafoodservice.integration.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ListePrixAppliqueeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ListePrixRecueVue;

/**
 * Port publié par le module integration et implémenté par la tarification (VF-28, EF-09) : une liste reçue par API est chargée par la
 * commande de la tarification, avec le même contrôle et la même quarantaine qu'un fichier (VF-03), source {@code API}. Integration
 * n'écrit jamais dans les tables de la tarification.
 */
public interface CibleListesPrix {

    /**
     * Charge la liste dans sa propre transaction.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ExceptionMetier si la tarification refuse la liste entière
     */
    ListePrixAppliqueeVue charger(LocataireId locataire, ListePrixRecueVue liste);
}
