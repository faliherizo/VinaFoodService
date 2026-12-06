package ca.vinaitsolution.vinafoodservice.traiteur.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Mets actifs proposables. */
public record ListerMetsTraiteurRequete(LocataireId locataire, Pagination pagination) {
}
