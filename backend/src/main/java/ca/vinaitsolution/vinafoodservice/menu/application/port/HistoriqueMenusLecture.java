package ca.vinaitsolution.vinafoodservice.menu.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ModificationMenuVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;

/** Historique des remplacements de repas d'un cycle (EF-27), du plus récent au plus ancien. */
public interface HistoriqueMenusLecture {

    Page<ModificationMenuVue> modifications(LocataireId locataire, CycleId cycle, Pagination pagination);
}
