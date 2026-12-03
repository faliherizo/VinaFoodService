package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.referentiel.application.critere.CriteresLectureCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.CatalogueLecture;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.CatalogueVue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.CorrespondanceVue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.ValeurCatalogueVue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.Correspondance;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CatalogueId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CodeCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.mappeur.CatalogueLigneMappeur;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.sql.CatalogueSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Types;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public class CatalogueLectureAdaptateur implements CatalogueLecture {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;
    private final CatalogueLigneMappeur lignes;

    public CatalogueLectureAdaptateur(JdbcClient jdbc, PorteeLocataire portee, CatalogueLigneMappeur lignes) {
        this.jdbc = jdbc;
        this.portee = portee;
        this.lignes = lignes;
    }

    @Override
    @ReferentielBorne
    @Transactional(readOnly = true)
    public List<CatalogueVue> catalogues(LocataireId locataire) {
        portee.appliquer(locataire);
        return jdbc.sql(CatalogueSql.CATALOGUES).param("locataire", locataire.valeur())
                .param("limite", ReferentielBorne.MAXIMUM)
                .query((ligne, rang) -> lignes.catalogueVue(ligne)).list();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CatalogueVue> catalogue(LocataireId locataire, CatalogueId id) {
        portee.appliquer(locataire);
        return jdbc.sql(CatalogueSql.CATALOGUE).param("locataire", locataire.valeur()).param("id", id.valeur())
                .query((ligne, rang) -> lignes.catalogueVue(ligne)).optional();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ValeurCatalogueVue> valeurs(LocataireId locataire, CriteresLectureCatalogue criteres,
                                            Pagination pagination) {
        portee.appliquer(locataire);
        List<ValeurCatalogueVue> elements = jdbc.sql(CatalogueSql.VALEURS).param("locataire", locataire.valeur())
                .param("catalogue", criteres.catalogue().valeur()).param("date", criteres.enVigueurLe().orElse(null), Types.DATE)
                .param("jour", criteres.aujourdhui()).param("limite", pagination.taille()).param("decalage", pagination.decalage())
                .query((ligne, rang) -> lignes.valeurVue(ligne)).list();
        long total = jdbc.sql(CatalogueSql.NOMBRE_VALEURS).param("locataire", locataire.valeur())
                .param("catalogue", criteres.catalogue().valeur()).param("date", criteres.enVigueurLe().orElse(null), Types.DATE)
                .query(Long.class).single();
        return new Page<>(elements, pagination.page(), pagination.taille(), total);
    }

    @Override
    @ReferentielBorne
    @Transactional(readOnly = true)
    public List<ValeurCatalogueVue> valeursBornees(LocataireId locataire, CatalogueId catalogue, LocalDate aujourdhui) {
        portee.appliquer(locataire);
        return jdbc.sql(CatalogueSql.VALEURS_BORNEES).param("locataire", locataire.valeur())
                .param("catalogue", catalogue.valeur()).param("jour", aujourdhui).param("limite", ReferentielBorne.MAXIMUM)
                .query((ligne, rang) -> lignes.valeurVue(ligne)).list();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CorrespondanceVue> correspondances(LocataireId locataire, CriteresLectureCatalogue criteres,
                                                   Pagination pagination) {
        portee.appliquer(locataire);
        List<CorrespondanceVue> elements = jdbc.sql(CatalogueSql.CORRESPONDANCES).param("locataire", locataire.valeur())
                .param("catalogue", criteres.catalogue().valeur()).param("date", criteres.enVigueurLe().orElse(null), Types.DATE)
                .param("jour", criteres.aujourdhui()).param("limite", pagination.taille()).param("decalage", pagination.decalage())
                .query((ligne, rang) -> lignes.correspondanceVue(ligne)).list();
        long total = jdbc.sql(CatalogueSql.NOMBRE_CORRESPONDANCES).param("locataire", locataire.valeur())
                .param("catalogue", criteres.catalogue().valeur()).param("date", criteres.enVigueurLe().orElse(null), Types.DATE)
                .query(Long.class).single();
        return new Page<>(elements, pagination.page(), pagination.taille(), total);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ValeurCatalogueVue> resoudre(LocataireId locataire, CodeCatalogue catalogue,
                                                 Correspondance.Origine origine, LocalDate jour) {
        portee.appliquer(locataire);
        return jdbc.sql(CatalogueSql.RESOLUTION).param("locataire", locataire.valeur())
                .param("catalogue", catalogue.valeur()).param("systeme", origine.systeme().valeur())
                .param("codeSource", origine.code().valeur()).param("jour", jour)
                .query((ligne, rang) -> lignes.valeurVue(ligne)).optional();
    }
}
