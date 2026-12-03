package ca.vinaitsolution.vinafoodservice.identite.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Correspondances groupe → rôle du tenant, paginées. */
public record ListerCorrespondancesGroupeRequete(LocataireId locataire, Pagination pagination) {
}
