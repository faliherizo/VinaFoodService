package ca.vinaitsolution.vinafoodservice.integration.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Tableau de bord des connecteurs, page par page. */
public record ListerConnecteursRequete(LocataireId locataire, Pagination pagination) {
}
