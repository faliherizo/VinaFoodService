package ca.vinaitsolution.vinafoodservice.inventaire.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

/** Registre de congélation d'un site (EF-44) : ce qui reste au congélateur, ou {@code tout} le registre. */
public record CongelationsSiteRequete(LocataireId locataire, SiteId site, boolean tout, Pagination pagination) {
}
