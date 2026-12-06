package ca.vinaitsolution.vinafoodservice.traiteur.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Demandes déposées par la personne authentifiée. */
public record MesDemandesRequete(LocataireId locataire, Acteur demandeur, Pagination pagination) {
}
