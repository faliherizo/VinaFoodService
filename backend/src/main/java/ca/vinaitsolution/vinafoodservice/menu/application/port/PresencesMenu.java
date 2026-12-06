package ca.vinaitsolution.vinafoodservice.menu.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.PresencesPrevuesVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Horizon;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;

/**
 * Présences prévues d'un site, repas par repas, par la stratégie du tenant (couche anticorruption vers le port publié
 * {@code PrevisionsPubliees} de la prévision, VF-16) ; la période d'une simulation ne dépasse pas 28 jours.
 */
public interface PresencesMenu {

    PresencesPrevuesVue prevues(LocataireId locataire, SiteId site, Horizon periode);
}
