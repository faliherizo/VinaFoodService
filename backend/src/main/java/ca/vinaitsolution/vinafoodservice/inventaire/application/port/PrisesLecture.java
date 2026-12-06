package ca.vinaitsolution.vinafoodservice.inventaire.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DernierComptageVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.LigneLueVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PriseLueVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PriseId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Lectures des prises d'inventaire (CQRS : aucune ne charge d'agrégat). */
public interface PrisesLecture {

    /** Prises du site, de la plus récemment commencée à la plus ancienne. */
    Page<PriseLueVue> prises(LocataireId locataire, SiteId site, Pagination pagination);

    /** Vide : prise inconnue ou d'un autre tenant. */
    Optional<PriseLueVue> prise(LocataireId locataire, PriseId prise);

    Optional<PriseLueVue> enCours(LocataireId locataire, SiteId site);

    Optional<PriseLueVue> derniereTerminee(LocataireId locataire, SiteId site);

    /** Lignes d'une prise : une par denrée à compter, bornées par le catalogue (≤ 6 000). */
    @ReferentielBorne
    List<LigneLueVue> lignes(LocataireId locataire, PriseId prise);

    /** Pour chaque denrée comptée à une prise terminée du site, son compte le plus récent (≤ 6 000). */
    @ReferentielBorne
    List<DernierComptageVue> derniersComptages(LocataireId locataire, SiteId site);

    /** Derniers comptes de chaque site demandé, en une lecture (VF-34b, ADR 0163) ; un site jamais compté est absent. */
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 6 000 derniers comptes (catalogue)")
    Map<SiteId, List<DernierComptageVue>> derniersComptagesDesSites(LocataireId locataire, Set<SiteId> sites);
}
