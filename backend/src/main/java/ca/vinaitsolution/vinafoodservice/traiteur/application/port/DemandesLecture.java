package ca.vinaitsolution.vinafoodservice.traiteur.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.traiteur.application.critere.CriteresDemandes;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.DemandeDetailVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.DemandeResumeVue;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DemandeId;

import java.util.Optional;

/** Projections des demandes de traiteur (CQRS, ADR 0003), lues sans charger d'agrégat. */
public interface DemandesLecture {

    /** Demandes déposées par cette personne, les plus récentes d'abord. */
    Page<DemandeResumeVue> duDemandeur(LocataireId locataire, Acteur demandeur, Pagination pagination);

    /** Demandes d'un site dans les états retenus, par jour et heure du service. */
    Page<DemandeResumeVue> duSite(LocataireId locataire, CriteresDemandes criteres, Pagination pagination);

    /** Vide si la demande est inconnue ou d'un autre tenant. */
    Optional<DemandeDetailVue> detail(LocataireId locataire, DemandeId demande);
}
