package ca.vinaitsolution.vinafoodservice.inventaire.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

/** Positions des denrées d'un site, par nom (EF-33). */
public record PositionsSiteRequete(LocataireId locataire, SiteId site, Pagination pagination) {
}
