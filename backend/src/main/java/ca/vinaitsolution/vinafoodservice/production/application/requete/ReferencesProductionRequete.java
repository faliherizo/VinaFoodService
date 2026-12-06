package ca.vinaitsolution.vinafoodservice.production.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;

/** Référentiels d'un site pour la production. */
public record ReferencesProductionRequete(LocataireId locataire, SiteId site) {
}
