package ca.vinaitsolution.vinafoodservice.inventaire.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PriseId;

/** Articles d'une prise, par nom. */
public record LignesPriseRequete(LocataireId locataire, PriseId prise, Pagination pagination) {
}
