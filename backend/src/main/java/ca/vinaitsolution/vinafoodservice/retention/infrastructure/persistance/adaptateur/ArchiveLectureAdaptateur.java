package ca.vinaitsolution.vinafoodservice.retention.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.retention.application.port.ArchiveLecture;
import ca.vinaitsolution.vinafoodservice.retention.application.vue.ContenuArchiveVue;
import ca.vinaitsolution.vinafoodservice.retention.application.vue.DocumentArchiveVue;
import ca.vinaitsolution.vinafoodservice.retention.infrastructure.persistance.jpa.ArchiveDocumentJpa;
import ca.vinaitsolution.vinafoodservice.retention.infrastructure.persistance.mappeur.ArchivePersistanceMappeur;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Archive du tenant en lecture (MT-08 c), en HQL (ADR 0189) : liste paginée projetée sans le contenu, du plus récemment archivé au plus
 * ancien, égalité tranchée par l'identifiant ; contenu d'un document relu par sa clé.
 */
@Repository
public class ArchiveLectureAdaptateur implements ArchiveLecture {

    private static final String FILTRE = " from ArchiveDocumentJpa d where d.locataireId = :locataire";
    private static final String CATEGORIE = " and d.categorie = :categorie";
    private static final String DENOMBREMENT = "select count(*)" + FILTRE;
    private static final String LISTE = "select new " + DocumentArchiveVue.class.getName()
            + "(d.id, d.famille, d.categorie, d.sourceId, d.referenceLe, d.archiveLe)" + FILTRE;
    private static final String ORDRE = " order by d.archiveLe desc, d.id";

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ArchiveLectureAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<DocumentArchiveVue> lister(LocataireId locataire, Optional<String> categorie, Pagination pagination) {
        portee.appliquer(locataire);
        String filtre = categorie.isPresent() ? CATEGORIE : "";
        long total = parametres(entites.createQuery(DENOMBREMENT + filtre, Long.class), locataire, categorie).getSingleResult();
        List<DocumentArchiveVue> elements = parametres(entites.createQuery(LISTE + filtre + ORDRE, DocumentArchiveVue.class), locataire,
                categorie).setFirstResult(pagination.decalage()).setMaxResults(pagination.taille()).getResultList();
        return new Page<>(elements, pagination.page(), pagination.taille(), total);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ContenuArchiveVue> contenu(LocataireId locataire, String document) {
        portee.appliquer(locataire);
        return Optional.ofNullable(entites.find(ArchiveDocumentJpa.class, new ArchiveDocumentJpa.Cle(locataire.valeur(),
                UUID.fromString(document)))).map(ArchivePersistanceMappeur::contenu);
    }

    private static <T> TypedQuery<T> parametres(TypedQuery<T> requete, LocataireId locataire, Optional<String> categorie) {
        requete.setParameter("locataire", locataire.valeur());
        categorie.ifPresent(valeur -> requete.setParameter("categorie", valeur));
        return requete;
    }
}
