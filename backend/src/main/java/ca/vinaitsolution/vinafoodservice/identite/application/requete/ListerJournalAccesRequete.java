package ca.vinaitsolution.vinafoodservice.identite.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Journal des accès du tenant, du plus récent au plus ancien, paginé. */
public record ListerJournalAccesRequete(LocataireId locataire, Pagination pagination) {
}
