package ca.vinaitsolution.vinafoodservice.retention.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Demandes de disposition du tenant. */
public record ListerDispositionsRequete(LocataireId locataire, Pagination pagination) {
}
