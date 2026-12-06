package ca.vinaitsolution.vinafoodservice.audit.application.port;

import ca.vinaitsolution.vinafoodservice.audit.application.critere.CriteresSaisies;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.TraceSaisie;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Journal des saisies du tenant, filtré et paginé côté serveur, de la plus récente à la plus ancienne (EF-62). */
public interface TracesSaisiesLecture {

    Page<TraceSaisie> lister(LocataireId locataire, CriteresSaisies criteres, Pagination pagination);
}
