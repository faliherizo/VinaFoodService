package ca.vinaitsolution.vinafoodservice.inventaire.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

/** Lieux, durées de conservation et surplus congelables d'un site. */
public record ReferencesCongelationRequete(LocataireId locataire, SiteId site) {
}
