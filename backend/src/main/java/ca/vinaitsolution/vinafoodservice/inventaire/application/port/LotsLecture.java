package ca.vinaitsolution.vinafoodservice.inventaire.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.critere.CriteresLots;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.LotLuVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

/** Lots d'un site dont la quantité restante est positive, par péremption croissante (sans péremption en dernier). */
public interface LotsLecture {

    Page<LotLuVue> lots(LocataireId locataire, SiteId site, CriteresLots criteres, Pagination pagination);
}
