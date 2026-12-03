package ca.vinaitsolution.vinafoodservice.retention.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.retention.application.vue.ContenuArchiveVue;
import ca.vinaitsolution.vinafoodservice.retention.application.vue.DocumentArchiveVue;

import java.util.Optional;

/** Archive du tenant (MT-08 c) : documents du plus récemment archivé au plus ancien, filtrés par catégorie ; contenu d'un document. */
public interface ArchiveLecture {

    Page<DocumentArchiveVue> lister(LocataireId locataire, Optional<String> categorie, Pagination pagination);

    /** Document en UUID textuel. */
    Optional<ContenuArchiveVue> contenu(LocataireId locataire, String document);
}
