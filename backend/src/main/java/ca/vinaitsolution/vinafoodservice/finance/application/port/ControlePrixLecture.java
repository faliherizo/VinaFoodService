package ca.vinaitsolution.vinafoodservice.finance.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresDemandes;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.DemandeDetailVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.DemandeVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.FournisseurFactureVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.LigneDemandeeVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ParametresControleVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FactureId;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Projections du contrôle des prix facturés (ADR 0003 : sans charger d'agrégat pour une liste). */
public interface ControlePrixLecture {

    /** Les demandes non refusées qui portent des lignes de ces factures (au plus une page de contrôle : 300 factures). */
    @LectureComposeeBornee(borne = "les factures d'une semaine contrôlée (≤ 300) ; une requête")
    List<LigneDemandeeVue> lignesDemandees(LocataireId locataire, Set<FactureId> factures);

    /** Les plus récentes d'abord (préparation décroissante), puis par numéro. */
    Page<DemandeVue> demandes(LocataireId locataire, CriteresDemandes criteres, Pagination pagination);

    Optional<DemandeDetailVue> demande(LocataireId locataire, DemandeId demande);

    /** Vide si le tenant n'a jamais enregistré de paramètres de contrôle. */
    Optional<ParametresControleVue> parametres(LocataireId locataire);

    /** Fournisseurs qui ont au moins une facture saisie, par nom (au plus 200). */
    @ReferentielBorne
    List<FournisseurFactureVue> fournisseurs(LocataireId locataire);
}
