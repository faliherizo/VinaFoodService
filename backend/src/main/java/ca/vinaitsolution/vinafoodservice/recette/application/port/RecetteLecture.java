package ca.vinaitsolution.vinafoodservice.recette.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.critere.CriteresRecettes;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.RecetteResumeVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.RecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.VersionLueVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;

import java.util.Optional;

/** Projections du bottin de recettes du tenant. */
public interface RecetteLecture {

    /** Recettes triées par nom normalisé, filtrées en base ; allergènes non calculés (liste vide). */
    Page<RecetteResumeVue> recettes(LocataireId locataire, CriteresRecettes criteres, Pagination pagination);

    /** Vide si la recette est inconnue ou d'un autre tenant. */
    Optional<RecetteVue> recette(LocataireId locataire, RecetteId recette);

    /** Vide si la recette ou ce numéro de version est inconnu. */
    Optional<VersionLueVue> version(LocataireId locataire, RecetteId recette, int numero);
}
