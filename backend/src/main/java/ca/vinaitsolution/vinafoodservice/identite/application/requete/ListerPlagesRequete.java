package ca.vinaitsolution.vinafoodservice.identite.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Plages réseau internes du tenant, paginées. */
public record ListerPlagesRequete(LocataireId locataire, Pagination pagination) {
}
