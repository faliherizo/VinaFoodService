package ca.vinaitsolution.vinafoodservice.prevision.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;

/** Existence d'un site du tenant, ouvert ou fermé (un site fermé garde son historique lisible) — anticorruption vers organisation. */
public interface SitesConnus {

    /** Vrai pour un site du tenant, ouvert ou fermé ; faux pour un site inconnu ou d'un autre tenant. */
    boolean existe(LocataireId locataire, SiteId site);
}
