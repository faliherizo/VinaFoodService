package ca.vinaitsolution.vinafoodservice.retention.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.retention.application.vue.ContenuArchiveVue;
import ca.vinaitsolution.vinafoodservice.retention.application.vue.DocumentArchiveVue;
import ca.vinaitsolution.vinafoodservice.retention.infrastructure.persistance.jpa.ArchiveDocumentJpa;

/** Document de l'archive relu par sa clé (entité) vers la vue publiée, contenu compris. */
public final class ArchivePersistanceMappeur {

    private ArchivePersistanceMappeur() {
    }

    public static ContenuArchiveVue contenu(ArchiveDocumentJpa document) {
        return new ContenuArchiveVue(new DocumentArchiveVue(document.id(), document.famille(), document.categorie(), document.sourceId(),
                document.referenceLe(), document.archiveLe()), document.contenu());
    }
}
