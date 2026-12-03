package ca.vinaitsolution.vinafoodservice.audit.application.requete;

import ca.vinaitsolution.vinafoodservice.audit.application.critere.CriteresJournal;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

public record ListerJournalRequete(LocataireId locataire, CriteresJournal criteres, Pagination pagination) {
}
