package ca.vinaitsolution.vinafoodservice.audit.application.port;

import ca.vinaitsolution.vinafoodservice.audit.application.critere.CriteresConsultations;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.ConsultationVue;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Journal des consultations sensibles du tenant, du plus récent au plus ancien. */
public interface ConsultationLecture {

    Page<ConsultationVue> lister(LocataireId locataire, CriteresConsultations criteres, Pagination pagination);
}
