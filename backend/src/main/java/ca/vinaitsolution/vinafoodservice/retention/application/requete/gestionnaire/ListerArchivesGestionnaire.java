package ca.vinaitsolution.vinafoodservice.retention.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.retention.application.port.ArchiveLecture;
import ca.vinaitsolution.vinafoodservice.retention.application.requete.ListerArchivesRequete;
import ca.vinaitsolution.vinafoodservice.retention.application.vue.DocumentArchiveVue;

/** Archive du tenant, paginée côté serveur (MT-08 c, règle 2) ; le filtre de catégorie est une valeur de liste, jamais du SQL. */
public class ListerArchivesGestionnaire {

    private final ArchiveLecture lecture;

    public ListerArchivesGestionnaire(ArchiveLecture lecture) {
        this.lecture = lecture;
    }

    public Page<DocumentArchiveVue> traiter(ListerArchivesRequete requete) {
        return lecture.lister(requete.locataire(), requete.categorie(), requete.pagination());
    }
}
