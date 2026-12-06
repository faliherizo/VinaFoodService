package ca.vinaitsolution.vinafoodservice.production.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.application.critere.CriteresPertes;

/** Pertes en vigueur d'un site sur une période d'au plus 31 jours. */
public record ListerPertesRequete(LocataireId locataire, CriteresPertes criteres, Pagination pagination) {
}
