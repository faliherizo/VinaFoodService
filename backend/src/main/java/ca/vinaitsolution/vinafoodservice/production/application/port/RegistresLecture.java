package ca.vinaitsolution.vinafoodservice.production.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.application.critere.CriteresPertes;
import ca.vinaitsolution.vinafoodservice.production.application.vue.PerteVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.SurplusVue;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;

import java.time.LocalDate;

/** Projections des registres des surplus et des pertes (EF-45, EF-46). */
public interface RegistresLecture {

    /** Surplus du site enregistrés au plus tard ce jour et encore utilisables ce jour, par date limite croissante. */
    Page<SurplusVue> surplus(LocataireId locataire, SiteId site, LocalDate jour, Pagination pagination);

    /** Pertes en vigueur (non remplacées par une correction) du site sur la période, récentes d'abord. */
    Page<PerteVue> pertes(LocataireId locataire, CriteresPertes criteres, Pagination pagination);
}
