package ca.vinaitsolution.vinafoodservice.finance.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Mets actifs qu'une production centralisée peut transférer. */
public record ListerMetsFinanceRequete(LocataireId locataire, Pagination pagination) {
}
