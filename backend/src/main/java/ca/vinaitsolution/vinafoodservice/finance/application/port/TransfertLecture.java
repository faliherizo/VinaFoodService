package ca.vinaitsolution.vinafoodservice.finance.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresTransferts;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.TransfertDetailVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.TransfertVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TransfertId;

import java.util.Optional;

/** Projections des transferts du tenant (ADR 0003 : sans charger l'agrégat). */
public interface TransfertLecture {

    /** Transferts d'un site selon le sens, du plus récent au plus ancien envoi. */
    Page<TransfertVue> transferts(LocataireId locataire, CriteresTransferts criteres, Pagination pagination);

    /** Le transfert, ses lignes et sa charge interne ; vide s'il est inconnu ou d'un autre tenant. */
    Optional<TransfertDetailVue> transfert(LocataireId locataire, TransfertId transfert);
}
