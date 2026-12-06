package ca.vinaitsolution.vinafoodservice.inventaire.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.CongelationLueVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Registre de congélation d'un site, par date limite croissante : ce qui reste au congélateur, ou tout le registre. Le restant d'une
 * denrée est celui de son lot congelé ; celui d'un surplus, la quantité congelée moins ses retraits.
 */
public interface CongelationsLecture {

    Page<CongelationLueVue> congelations(LocataireId locataire, SiteId site, boolean seulementAuCongelateur, Pagination pagination);

    /**
     * Inscriptions encore au congélateur de ces sites dont la date limite tombe au plus tard ce jour, en une lecture (VF-34b,
     * ADR 0163) : par site, les {@code parSite} premières à échéance ; un site sans inscription à échéance est absent.
     */
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, les « parSite » (≤ 100) premières inscriptions à échéance")
    Map<SiteId, List<CongelationLueVue>> congelationsAEcheance(LocataireId locataire, Set<SiteId> sites, LocalDate auPlusTard,
                                                               int parSite);
}
