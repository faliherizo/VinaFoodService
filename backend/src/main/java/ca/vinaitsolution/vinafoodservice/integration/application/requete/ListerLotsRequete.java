package ca.vinaitsolution.vinafoodservice.integration.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Lots de reprise du tenant, du plus récent au plus ancien. */
public record ListerLotsRequete(LocataireId locataire, Pagination pagination) {
}
