package ca.vinaitsolution.vinafoodservice.retention.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

public record ListerPurgesRequete(LocataireId locataire, Pagination pagination) {
}
