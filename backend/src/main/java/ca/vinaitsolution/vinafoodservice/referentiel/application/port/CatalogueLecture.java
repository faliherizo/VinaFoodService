package ca.vinaitsolution.vinafoodservice.referentiel.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.referentiel.application.critere.CriteresLectureCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.CatalogueVue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.CorrespondanceVue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.ValeurCatalogueVue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.Correspondance;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CatalogueId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CodeCatalogue;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Projections des catalogues du tenant ; « en vigueur » s'évalue au jour fourni par l'appelant. */
public interface CatalogueLecture {

    @ReferentielBorne
    List<CatalogueVue> catalogues(LocataireId locataire);

    Optional<CatalogueVue> catalogue(LocataireId locataire, CatalogueId id);

    Page<ValeurCatalogueVue> valeurs(LocataireId locataire, CriteresLectureCatalogue criteres, Pagination pagination);

    /** Valeurs d'un catalogue, par ordre d'affichage (les {@value ReferentielBorne#MAXIMUM} premières), retirées comprises. */
    @ReferentielBorne
    List<ValeurCatalogueVue> valeursBornees(LocataireId locataire, CatalogueId catalogue, LocalDate aujourdhui);

    Page<CorrespondanceVue> correspondances(LocataireId locataire, CriteresLectureCatalogue criteres,
                                            Pagination pagination);

    /** Valeur cible de la correspondance en vigueur le jour {@code jour} pour cette origine, dans le catalogue de ce code. */
    Optional<ValeurCatalogueVue> resoudre(LocataireId locataire, CodeCatalogue catalogue, Correspondance.Origine origine,
                                          LocalDate jour);
}
