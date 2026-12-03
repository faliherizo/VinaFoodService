package ca.vinaitsolution.vinafoodservice.audit.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.audit.application.port.ConsultationLecture;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.ListerConsultationsRequete;
import ca.vinaitsolution.vinafoodservice.audit.application.validator.PeriodeJournalValidation;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.ConsultationVue;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;

/** Journal des consultations sensibles, paginé côté serveur, période de 366 jours au plus (MT-09 c, règle 1, CA-4). */
public class ListerConsultationsGestionnaire {

    private final ConsultationLecture lecture;

    public ListerConsultationsGestionnaire(ConsultationLecture lecture) {
        this.lecture = lecture;
    }

    public Page<ConsultationVue> traiter(ListerConsultationsRequete requete) {
        PeriodeJournalValidation.controler(requete.criteres().debut(), requete.criteres().fin());
        return lecture.lister(requete.locataire(), requete.criteres(), requete.pagination());
    }
}
