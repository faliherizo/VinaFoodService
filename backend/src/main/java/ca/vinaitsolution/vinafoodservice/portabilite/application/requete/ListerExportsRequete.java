package ca.vinaitsolution.vinafoodservice.portabilite.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

public record ListerExportsRequete(LocataireId locataire, Pagination pagination) {
}
