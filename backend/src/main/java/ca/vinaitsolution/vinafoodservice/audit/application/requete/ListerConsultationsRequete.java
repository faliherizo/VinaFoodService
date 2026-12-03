package ca.vinaitsolution.vinafoodservice.audit.application.requete;

import ca.vinaitsolution.vinafoodservice.audit.application.critere.CriteresConsultations;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

public record ListerConsultationsRequete(LocataireId locataire, CriteresConsultations criteres, Pagination pagination) {
}
