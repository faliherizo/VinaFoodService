package ca.vinaitsolution.vinafoodservice.retention.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.retention.application.vue.DispositionVue;

/** Demandes de disposition du tenant, de la plus récente à la plus ancienne (MT-08 c). */
public interface DispositionLecture {

    Page<DispositionVue> lister(LocataireId locataire, Pagination pagination);
}
