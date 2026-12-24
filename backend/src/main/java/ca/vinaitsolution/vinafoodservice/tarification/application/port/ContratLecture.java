package ca.vinaitsolution.vinafoodservice.tarification.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.tarification.application.critere.CriteresContrats;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ContratDetailVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ContratVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ContratId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Projections des contrats d'approvisionnement ; l'état est évalué au jour donné. */
public interface ContratLecture {

    /** Les plus récents d'abord (début décroissant), puis par numéro. */
    Page<ContratVue> contrats(LocataireId locataire, CriteresContrats criteres, Pagination pagination);

    Optional<ContratDetailVue> contrat(LocataireId locataire, ContratId contrat, LocalDate aujourdhui);

    /**
     * Fournisseurs des contrats non échus au jour qui desservent au moins un de ces sites (périmètre d'un chef de site ou d'un
     * prestataire, ADR 0139) ; vide si aucun. Au plus {@value ReferentielBorne#MAXIMUM} : ce résultat devient une liste {@code IN} des
     * lectures de listes de prix (VF-87).
     *
     * @throws ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.FournisseursVisiblesTropNombreux au-delà de la borne,
     *                                                                                plutôt qu'une liste tronquée
     */
    @ReferentielBorne
    Set<FournisseurId> fournisseursDesservant(LocataireId locataire, Set<SiteId> sites, LocalDate aujourdhui);

    /**
     * Fournisseurs des contrats non échus au jour, regroupés par site desservi, pour tous les sites demandés en une lecture (VF-81,
     * ADR 0163) ; un site qu'aucun contrat ne dessert est absent.
     */
    @ReferentielBorne
    Map<SiteId, Set<FournisseurId>> fournisseursParSite(LocataireId locataire, Set<SiteId> sites, LocalDate aujourdhui);
}
