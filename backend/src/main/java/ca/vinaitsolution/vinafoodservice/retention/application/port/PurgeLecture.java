package ca.vinaitsolution.vinafoodservice.retention.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.retention.application.vue.PurgeVue;

/** Registre des purges du tenant, de la plus récente à la plus ancienne. */
public interface PurgeLecture {

    Page<PurgeVue> lister(LocataireId locataire, Pagination pagination);
}
