package ca.vinaitsolution.vinafoodservice.finance.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.TauxChangeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;

import java.util.Optional;

/** Lecture du référentiel des taux de change (VF-44 ; ADR 0003, 0172). */
public interface TauxChangeLecture {

    /** Taux filtrés par devise, de la date d'effet la plus récente à la plus ancienne, puis du dernier ajout au premier. */
    Page<TauxChangeVue> taux(LocataireId locataire, Optional<Devise> devise, Pagination pagination);
}
