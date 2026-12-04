package ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.catalogue.application.critere.CriteresDenrees;
import ca.vinaitsolution.vinafoodservice.catalogue.application.port.DenreeLecture;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.DenreeDetailVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.DenreeResumeVue;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.depot.DenreeDepot;
import ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.jpa.DenreeJpa;
import ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.mappeur.CatalogueVueMappeur;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * Projections du catalogue : filtres et pagination en base, par une requête JPQL au texte fixe et entièrement paramétrée (un
 * filtre absent est neutralisé par son indicateur, jamais par concaténation). La recherche ignore la casse et échappe {@code %},
 * {@code _} et {@code !} (caractère d'échappement).
 */
@Component
public class DenreeLectureAdaptateur implements DenreeLecture {

    private static final UUID AUCUN = new UUID(0, 0);
    private static final String FILTRES = """
             from DenreeJpa d where d.locataireId = :locataire
             and (:inclureRetirees = true or d.estActive = true)
             and (:toutesCategories = true or d.categorieId = :categorie)
             and (:tousAllergenes = true or exists (select 1 from DenreeJpa d2 join d2.allergenes a
                  where d2.id = d.id and a.allergeneId = :allergene))
             and (:sansRecherche = true or lower(d.nom) like :motif escape '!' or lower(d.code) like :motif escape '!'
                  or exists (select 1 from DenreeJpa d3 join d3.articles ar
                  where d3.id = d.id and lower(ar.codeProduit) like :motif escape '!'))
            """;
    private static final String PAGE = "select d" + FILTRES + " order by lower(d.nom), d.code, d.id";
    private static final String TOTAL = "select count(d)" + FILTRES;

    private final DenreeDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public DenreeLectureAdaptateur(DenreeDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<DenreeResumeVue> denrees(LocataireId locataire, CriteresDenrees criteres, Pagination pagination) {
        portee.appliquer(locataire);
        TypedQuery<DenreeJpa> page = parametrer(entites.createQuery(PAGE, DenreeJpa.class), locataire, criteres)
                .setFirstResult(pagination.decalage()).setMaxResults(pagination.taille());
        long total = parametrer(entites.createQuery(TOTAL, Long.class), locataire, criteres).getSingleResult();
        return new Page<>(page.getResultList().stream().map(CatalogueVueMappeur::resume).toList(), pagination.page(),
                pagination.taille(), total);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DenreeDetailVue> denree(LocataireId locataire, DenreeId denree) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndId(locataire.valeur(), denree.valeur()).map(CatalogueVueMappeur::detail);
    }

    private static <T> TypedQuery<T> parametrer(TypedQuery<T> requete, LocataireId locataire, CriteresDenrees criteres) {
        return requete.setParameter("locataire", locataire.valeur())
                .setParameter("inclureRetirees", criteres.inclureRetirees())
                .setParameter("toutesCategories", criteres.categorie().isEmpty())
                .setParameter("categorie", criteres.categorie().orElse(AUCUN))
                .setParameter("tousAllergenes", criteres.allergene().isEmpty())
                .setParameter("allergene", criteres.allergene().orElse(AUCUN))
                .setParameter("sansRecherche", criteres.recherche().isEmpty())
                .setParameter("motif", criteres.recherche().map(DenreeLectureAdaptateur::motif).orElse("%"));
    }

    /** Contient le texte, sans tenir compte de la casse ; les caractères spéciaux de LIKE sont échappés par {@code !}. */
    static String motif(String recherche) {
        String echappe = recherche.toLowerCase(Locale.ROOT).replace("!", "!!").replace("%", "!%").replace("_", "!_");
        return "%" + echappe + "%";
    }
}
