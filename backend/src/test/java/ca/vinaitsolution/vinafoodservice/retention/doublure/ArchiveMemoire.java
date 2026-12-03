package ca.vinaitsolution.vinafoodservice.retention.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.retention.application.port.ArchiveLecture;
import ca.vinaitsolution.vinafoodservice.retention.application.vue.ContenuArchiveVue;
import ca.vinaitsolution.vinafoodservice.retention.application.vue.DocumentArchiveVue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Archive fixée par le test (un seul tenant) : documents filtrés par catégorie et paginés comme l'adaptateur. */
public final class ArchiveMemoire implements ArchiveLecture {

    private final List<ContenuArchiveVue> documents = new ArrayList<>();
    private final LocataireId locataire;

    public ArchiveMemoire(LocataireId locataire) {
        this.locataire = locataire;
    }

    public void archiver(ContenuArchiveVue document) {
        documents.add(document);
    }

    @Override
    public Page<DocumentArchiveVue> lister(LocataireId tenant, Optional<String> categorie, Pagination pagination) {
        List<DocumentArchiveVue> retenus = documents.stream().filter(document -> tenant.equals(locataire))
                .map(ContenuArchiveVue::document).filter(document -> categorie.map(document.categorie()::equals).orElse(true)).toList();
        return new Page<>(retenus.stream().skip(pagination.decalage()).limit(pagination.taille()).toList(), pagination.page(),
                pagination.taille(), retenus.size());
    }

    @Override
    public Optional<ContenuArchiveVue> contenu(LocataireId tenant, String document) {
        return documents.stream().filter(contenu -> tenant.equals(locataire) && contenu.document().id().toString().equals(document)).findFirst();
    }
}
