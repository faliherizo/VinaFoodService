package ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AnnuaireLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.ListerJournalAccesRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.EntreeJournalAccesVue;

/** Lecture paginée pour l'administration des accès (ADR 0045). */
public class ListerJournalAccesGestionnaire {

    private final AnnuaireLecture lecture;

    public ListerJournalAccesGestionnaire(AnnuaireLecture lecture) {
        this.lecture = lecture;
    }

    public Page<EntreeJournalAccesVue> traiter(ListerJournalAccesRequete requete) {
        return lecture.journal(requete.locataire(), requete.pagination());
    }
}
