package ca.vinaitsolution.vinafoodservice.inventaire.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

/** Prises d'inventaire d'un site, de la plus récente à la plus ancienne. */
public record PrisesSiteRequete(LocataireId locataire, SiteId site, Pagination pagination) {
}
