package ca.vinaitsolution.vinafoodservice.production.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;

import java.time.LocalDate;

/** Surplus d'un site encore utilisables un jour donné. */
public record ListerSurplusRequete(LocataireId locataire, SiteId site, LocalDate jour, Pagination pagination) {
}
