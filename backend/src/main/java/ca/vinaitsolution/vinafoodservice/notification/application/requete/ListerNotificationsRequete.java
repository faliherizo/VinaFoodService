package ca.vinaitsolution.vinafoodservice.notification.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

public record ListerNotificationsRequete(LocataireId locataire, Pagination pagination) {
}
