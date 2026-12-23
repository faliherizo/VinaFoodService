package ca.vinaitsolution.vinafoodservice.finance.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.PartBudget;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresEcritures;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresFenetre;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CompteAPayerVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CumulJourVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CumulSiteJourVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CumulSiteVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.EcritureVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.PrevisionnelSaisiVue;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Lectures du journal financier (VF-22 ; ADR 0003, 0160) : cumuls agrégés en base, écritures et comptes à payer paginés. */
public interface EcrituresLecture {

    @LectureComposeeBornee(borne = "≤ 200 sites × 5 natures ; une requête agrégée")
    List<CumulSiteVue> cumulsParSite(LocataireId locataire, CriteresFenetre fenetre);

    @LectureComposeeBornee(borne = "≤ 366 jours × 5 natures ; une requête agrégée")
    List<CumulJourVue> cumulsParJour(LocataireId locataire, CriteresFenetre fenetre);

    /** Cumuls par site et par jour, pour attribuer les écritures d'un site à ses budgets par leur date (ADR 0173). */
    @LectureComposeeBornee(borne = "≤ 200 sites × 366 jours × 5 natures ; une requête agrégée")
    List<CumulSiteJourVue> cumulsParSiteEtJour(LocataireId locataire, CriteresFenetre fenetre);

    /** Écritures filtrées, des plus récentes aux plus anciennes. */
    Page<EcritureVue> ecritures(LocataireId locataire, CriteresEcritures criteres, Pagination pagination);

    /** Factures datées dans l'exercice, avec leurs débours, des plus récentes aux plus anciennes. */
    Page<CompteAPayerVue> comptesAPayer(LocataireId locataire, CriteresEcritures criteres, Pagination pagination);

    Optional<LocalDate> derniereEcriture(LocataireId locataire);

    /**
     * Dernier prévisionnel saisi par site et par semaine dont le lundi est dans la fenêtre, dans la part (ADR 0195) : toutes les saisies
     * pour le site entier, les seules saisies de son prestataire pour un prestataire, aucune sinon.
     */
    @LectureComposeeBornee(borne = "≤ 20 sites × 6 semaines ; une requête")
    List<PrevisionnelSaisiVue> previsionnels(LocataireId locataire, CriteresFenetre fenetre, PartBudget part);
}
