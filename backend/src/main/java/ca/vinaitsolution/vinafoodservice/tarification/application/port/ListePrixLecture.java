package ca.vinaitsolution.vinafoodservice.tarification.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.tarification.application.critere.CriteresListesPrix;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.LignePrixVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ListePrixVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ListePrixId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.StatutLigne;

import java.util.Optional;

/** Projections des listes de prix et de leurs lignes, filtrées et paginées en base. */
public interface ListePrixLecture {

    /** Les plus récentes en vigueur d'abord, puis les dernières chargées. */
    Page<ListePrixVue> listes(LocataireId locataire, CriteresListesPrix criteres, Pagination pagination);

    Optional<ListePrixVue> liste(LocataireId locataire, ListePrixId liste);

    /** Lignes dans l'ordre du fichier ; vide pour une liste inconnue. */
    Page<LignePrixVue> lignes(LocataireId locataire, ListePrixId liste, Optional<StatutLigne> statut, Pagination pagination);
}
