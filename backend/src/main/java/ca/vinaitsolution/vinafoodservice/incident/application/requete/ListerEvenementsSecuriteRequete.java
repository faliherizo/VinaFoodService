package ca.vinaitsolution.vinafoodservice.incident.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

public record ListerEvenementsSecuriteRequete(LocataireId locataire, Pagination pagination) {
}
