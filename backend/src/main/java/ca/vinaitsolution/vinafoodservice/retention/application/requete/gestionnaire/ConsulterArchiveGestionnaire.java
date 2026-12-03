package ca.vinaitsolution.vinafoodservice.retention.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.retention.application.port.ArchiveLecture;
import ca.vinaitsolution.vinafoodservice.retention.application.requete.ConsulterArchiveRequete;
import ca.vinaitsolution.vinafoodservice.retention.application.vue.ContenuArchiveVue;

import java.util.Optional;

/** Contenu d'un document de l'archive (MT-08 c, règle 2) ; document d'un autre tenant : vide (404). */
public class ConsulterArchiveGestionnaire {

    private final ArchiveLecture lecture;

    public ConsulterArchiveGestionnaire(ArchiveLecture lecture) {
        this.lecture = lecture;
    }

    public Optional<ContenuArchiveVue> traiter(ConsulterArchiveRequete requete) {
        return lecture.contenu(requete.locataire(), requete.document().toString());
    }
}
