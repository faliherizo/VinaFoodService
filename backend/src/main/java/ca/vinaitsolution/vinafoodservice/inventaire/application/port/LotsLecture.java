package ca.vinaitsolution.vinafoodservice.inventaire.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.critere.CriteresLots;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.LotLuVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Lots d'un site dont la quantité restante est positive, par péremption croissante (sans péremption en dernier). */
public interface LotsLecture {

    Page<LotLuVue> lots(LocataireId locataire, SiteId site, CriteresLots criteres, Pagination pagination);

    /**
     * Lots en stock de ces sites dont la péremption tombe au plus tard ce jour, en une lecture (VF-34b, ADR 0163) : par site, les
     * {@code parSite} premiers périmés ; un site sans lot à échéance est absent.
     */
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, les « parSite » (≤ 100) premiers lots à échéance")
    Map<SiteId, List<LotLuVue>> lotsAEcheance(LocataireId locataire, Set<SiteId> sites, LocalDate auPlusTard, int parSite);
}
