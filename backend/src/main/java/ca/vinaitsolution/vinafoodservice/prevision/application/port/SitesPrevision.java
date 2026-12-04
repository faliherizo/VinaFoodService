package ca.vinaitsolution.vinafoodservice.prevision.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;

/** Sites du tenant vus depuis la prévision (couche anticorruption vers le module organisation). */
public interface SitesPrevision {

    /** Vrai pour un site du tenant ouvert aujourd'hui ; faux pour un site inconnu, fermé ou d'un autre tenant. */
    boolean estOuvert(LocataireId locataire, SiteId site);
}
