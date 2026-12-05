package ca.vinaitsolution.vinafoodservice.cout.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.SiteId;

/** Existence d'un site du tenant, ouvert ou fermé — anticorruption vers le module organisation. */
public interface SitesCout {

    /** Vrai pour un site du tenant ; faux pour un site inconnu ou d'un autre tenant. */
    boolean existe(LocataireId locataire, SiteId site);
}
