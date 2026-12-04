package ca.vinaitsolution.vinafoodservice.catalogue.application.port;

import ca.vinaitsolution.vinafoodservice.catalogue.application.critere.CriteresDenrees;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.DenreeDetailVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.DenreeResumeVue;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;

/** Projections du catalogue des denrées du tenant. */
public interface DenreeLecture {

    /** Denrées triées par nom puis par code, filtrées en base selon les critères (EF-29). */
    Page<DenreeResumeVue> denrees(LocataireId locataire, CriteresDenrees criteres, Pagination pagination);

    /** Fiche complète, valeurs nutritives brutes (sans pourcentage de la valeur quotidienne) ; vide si inconnue ou d'un autre tenant. */
    Optional<DenreeDetailVue> denree(LocataireId locataire, DenreeId denree);
}
