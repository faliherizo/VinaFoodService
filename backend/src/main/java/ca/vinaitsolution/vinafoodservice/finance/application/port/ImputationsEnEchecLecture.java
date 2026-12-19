package ca.vinaitsolution.vinafoodservice.finance.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ImputationEnEchecVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatReprise;

import java.util.Optional;

/** Lecture paginée de la file de reprise des imputations (VF-41), des plus récentes aux plus anciennes, filtrée par état. */
public interface ImputationsEnEchecLecture {

    Page<ImputationEnEchecVue> imputations(LocataireId locataire, Optional<EtatReprise> etat, Pagination pagination);
}
