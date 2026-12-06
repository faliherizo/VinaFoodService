package ca.vinaitsolution.vinafoodservice.inventaire.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.critere.CriteresMouvements;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.BilanLuVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.MouvementLuVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PositionVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.StockSiteVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PriseId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Lectures du journal (CQRS : aucune ne charge d'agrégat). */
public interface MouvementsLecture {

    /** Positions des denrées qui ont un mouvement au site, bornées par le catalogue (≤ 6 000). */
    @ReferentielBorne
    List<PositionVue> positionsDuSite(LocataireId locataire, SiteId site);

    /** Positions de ces denrées au site (≤ 6 000) ; une denrée sans mouvement est absente. */
    @ReferentielBorne
    List<PositionVue> positionsDesDenrees(LocataireId locataire, SiteId site, Set<DenreeId> denrees);

    /** Positions de chaque site demandé, en une lecture (VF-34b, ADR 0163) ; un site sans mouvement est absent. */
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 6 000 positions (catalogue)")
    Map<SiteId, List<PositionVue>> positionsDesSites(LocataireId locataire, Set<SiteId> sites);

    /** Valeur et nombre de denrées en stock de chaque site qui a un mouvement (≤ 200 sites). */
    @ReferentielBorne
    List<StockSiteVue> stocks(LocataireId locataire);

    /** Mouvements du site, du plus récent au plus ancien. */
    Page<MouvementLuVue> mouvements(LocataireId locataire, SiteId site, CriteresMouvements criteres, Pagination pagination);

    /** Sommes par denrée, nature et signe sur la période des critères. */
    @LectureComposeeBornee(borne = "période ≤ 366 jours ; ≤ 6 000 denrées × 6 natures × 2 signes")
    List<BilanLuVue> bilan(LocataireId locataire, SiteId site, CriteresMouvements criteres);

    /** Valeur des ajustements écrits à la terminaison de cette prise ; vide s'il n'y en a aucun. */
    Optional<BigDecimal> valeurDesEcarts(LocataireId locataire, PriseId prise);
}
