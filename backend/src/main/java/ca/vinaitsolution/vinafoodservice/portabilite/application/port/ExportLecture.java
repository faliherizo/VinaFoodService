package ca.vinaitsolution.vinafoodservice.portabilite.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.portabilite.application.vue.ExportVue;

/** Registre des exports du tenant, du plus récent au plus ancien. */
public interface ExportLecture {

    Page<ExportVue> lister(LocataireId locataire, Pagination pagination);
}
