package ca.vinaitsolution.vinafoodservice.inventaire.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.CongelationLueVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

/**
 * Registre de congélation d'un site, par date limite croissante : ce qui reste au congélateur, ou tout le registre. Le restant d'une
 * denrée est celui de son lot congelé ; celui d'un surplus, la quantité congelée moins ses retraits.
 */
public interface CongelationsLecture {

    Page<CongelationLueVue> congelations(LocataireId locataire, SiteId site, boolean seulementAuCongelateur, Pagination pagination);
}
