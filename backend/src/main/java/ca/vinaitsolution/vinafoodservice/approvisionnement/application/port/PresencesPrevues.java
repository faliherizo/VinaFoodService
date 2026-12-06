package ca.vinaitsolution.vinafoodservice.approvisionnement.application.port;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.PresencesPrevuesVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PeriodeBesoins;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Présences prévues par repas au site (couche anticorruption vers le module prevision, VF-16), avec la stratégie qui les prévoit. */
public interface PresencesPrevues {

    PresencesPrevuesVue prevues(LocataireId locataire, SiteId site, PeriodeBesoins periode);
}
