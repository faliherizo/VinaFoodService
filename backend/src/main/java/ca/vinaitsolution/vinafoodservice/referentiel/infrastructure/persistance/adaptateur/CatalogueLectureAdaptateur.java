package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.critere.CriteresLectureCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.CatalogueLecture;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.CatalogueVue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.CorrespondanceVue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.ValeurCatalogueVue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.Correspondance;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CatalogueId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CodeCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.jpa.CatalogueJpa;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.jpa.CorrespondanceCodeJpa;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.jpa.ValeurCatalogueJpa;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.mappeur.CataloguePersistanceMappeur;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.springframework.dao.support.DataAccessUtils;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Lectures des catalogues en HQL (ADR 0189) : une requête par liste bornée, deux par page (éléments, total). Le filtre de date
 * facultatif est un fragment constant ajouté seulement s'il est demandé ; « en vigueur ce jour » est calculé par le mappeur.
 */
@Repository
public class CatalogueLectureAdaptateur implements CatalogueLecture {

    private static final String CATALOGUES = "select c from CatalogueJpa c where c.locataireId = :locataire";
    private static final String VALEURS = " from ValeurCatalogueJpa v where v.locataireId = :locataire and v.catalogueId = :catalogue";
    private static final String VALEURS_EN_VIGUEUR = " and v.effetDu <= :date and (v.effetAu is null or :date < v.effetAu)";
    private static final String ORDRE_VALEURS = " order by v.ordre, v.code";
    private static final String CORRESPONDANCES = " from CorrespondanceCodeJpa c where c.locataireId = :locataire and c.catalogueId = :catalogue";
    private static final String CORRESPONDANCES_EN_VIGUEUR = " and c.effetDu <= :date and (c.effetAu is null or :date < c.effetAu)";
    private static final String CORRESPONDANCES_ET_VALEURS = """
            select c, v.code from CorrespondanceCodeJpa c
            join ValeurCatalogueJpa v on v.locataireId = c.locataireId and v.id = c.valeurCatalogueId
            where c.locataireId = :locataire and c.catalogueId = :catalogue""";
    private static final String ORDRE_CORRESPONDANCES = " order by c.systemeSource, c.codeSource, c.effetDu desc, c.id";
    private static final String RESOLUTION = """
            select v from ValeurCatalogueJpa v
            join CorrespondanceCodeJpa c on c.locataireId = v.locataireId and c.valeurCatalogueId = v.id
            join CatalogueJpa k on k.locataireId = c.locataireId and k.id = c.catalogueId
            where c.locataireId = :locataire and k.code = :catalogue and c.systemeSource = :systeme and c.codeSource = :codeSource
              and c.effetDu <= :jour and (c.effetAu is null or :jour < c.effetAu)""";

    private final EntityManager entites;
    private final PorteeLocataire portee;
    private final CataloguePersistanceMappeur mappeur;

    public CatalogueLectureAdaptateur(EntityManager entites, PorteeLocataire portee, CataloguePersistanceMappeur mappeur) {
        this.entites = entites;
        this.portee = portee;
        this.mappeur = mappeur;
    }

    @Override
    @ReferentielBorne
    @Transactional(readOnly = true)
    public List<CatalogueVue> catalogues(LocataireId locataire) {
        portee.appliquer(locataire);
        return entites.createQuery(CATALOGUES + " order by c.code", CatalogueJpa.class).setParameter("locataire", locataire.valeur())
                .setMaxResults(ReferentielBorne.MAXIMUM).getResultList().stream().map(mappeur::catalogueVue).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CatalogueVue> catalogue(LocataireId locataire, CatalogueId id) {
        portee.appliquer(locataire);
        return entites.createQuery(CATALOGUES + " and c.id = :id", CatalogueJpa.class).setParameter("locataire", locataire.valeur())
                .setParameter("id", id.valeur()).setMaxResults(1).getResultList().stream().findFirst().map(mappeur::catalogueVue);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ValeurCatalogueVue> valeurs(LocataireId locataire, CriteresLectureCatalogue criteres, Pagination pagination) {
        portee.appliquer(locataire);
        String filtre = VALEURS + criteres.enVigueurLe().map(date -> VALEURS_EN_VIGUEUR).orElse("");
        List<ValeurCatalogueVue> elements = filtrer(entites.createQuery("select v" + filtre + ORDRE_VALEURS, ValeurCatalogueJpa.class),
                locataire, criteres).setFirstResult(pagination.decalage()).setMaxResults(pagination.taille()).getResultList().stream()
                .map(valeur -> mappeur.valeurVue(valeur, criteres.aujourdhui())).toList();
        long total = filtrer(entites.createQuery("select count(*)" + filtre, Long.class), locataire, criteres).getSingleResult();
        return new Page<>(elements, pagination.page(), pagination.taille(), total);
    }

    @Override
    @ReferentielBorne
    @Transactional(readOnly = true)
    public List<ValeurCatalogueVue> valeursBornees(LocataireId locataire, CatalogueId catalogue, LocalDate aujourdhui) {
        portee.appliquer(locataire);
        return entites.createQuery("select v" + VALEURS + ORDRE_VALEURS, ValeurCatalogueJpa.class)
                .setParameter("locataire", locataire.valeur()).setParameter("catalogue", catalogue.valeur())
                .setMaxResults(ReferentielBorne.MAXIMUM).getResultList().stream().map(valeur -> mappeur.valeurVue(valeur, aujourdhui)).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CorrespondanceVue> correspondances(LocataireId locataire, CriteresLectureCatalogue criteres, Pagination pagination) {
        portee.appliquer(locataire);
        String enVigueur = criteres.enVigueurLe().map(date -> CORRESPONDANCES_EN_VIGUEUR).orElse("");
        List<CorrespondanceVue> elements = filtrer(entites.createQuery(CORRESPONDANCES_ET_VALEURS + enVigueur + ORDRE_CORRESPONDANCES,
                Object[].class), locataire, criteres).setFirstResult(pagination.decalage()).setMaxResults(pagination.taille())
                .getResultList().stream().map(ligne -> mappeur.correspondanceVue((CorrespondanceCodeJpa) ligne[0], (String) ligne[1],
                        criteres.aujourdhui())).toList();
        long total = filtrer(entites.createQuery("select count(*)" + CORRESPONDANCES + enVigueur, Long.class), locataire, criteres)
                .getSingleResult();
        return new Page<>(elements, pagination.page(), pagination.taille(), total);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ValeurCatalogueVue> resoudre(LocataireId locataire, CodeCatalogue catalogue, Correspondance.Origine origine,
                                                 LocalDate jour) {
        portee.appliquer(locataire);
        List<ValeurCatalogueJpa> valeurs = entites.createQuery(RESOLUTION, ValeurCatalogueJpa.class)
                .setParameter("locataire", locataire.valeur()).setParameter("catalogue", catalogue.valeur())
                .setParameter("systeme", origine.systeme().valeur()).setParameter("codeSource", origine.code().valeur())
                .setParameter("jour", jour).setMaxResults(2).getResultList();
        return DataAccessUtils.optionalResult(valeurs).map(valeur -> mappeur.valeurVue(valeur, jour));
    }

    private static <T> TypedQuery<T> filtrer(TypedQuery<T> requete, LocataireId locataire, CriteresLectureCatalogue criteres) {
        requete.setParameter("locataire", locataire.valeur()).setParameter("catalogue", criteres.catalogue().valeur());
        criteres.enVigueurLe().ifPresent(date -> requete.setParameter("date", date));
        return requete;
    }
}
