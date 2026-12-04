package ca.vinaitsolution.vinafoodservice.identite.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Groupes provisionnés et leurs rôles liés, pour l'administration du tenant. */
public record ListerRolesGroupesRequete(LocataireId locataire, Pagination pagination) {
}
