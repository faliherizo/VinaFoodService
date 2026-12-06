package ca.vinaitsolution.vinafoodservice.production.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Mets actifs du bottin, par page. */
public record ListerMetsRequete(LocataireId locataire, Pagination pagination) {
}
