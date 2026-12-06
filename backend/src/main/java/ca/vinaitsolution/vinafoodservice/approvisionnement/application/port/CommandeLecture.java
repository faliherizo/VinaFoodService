package ca.vinaitsolution.vinafoodservice.approvisionnement.application.port;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.critere.CriteresCommandes;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeDetailVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;

/** Projections des commandes du tenant (ADR 0003 : sans charger l'agrégat). */
public interface CommandeLecture {

    /** Commandes de la plus récente à la plus ancienne préparation, selon les critères (filtres et visibilité). */
    Page<CommandeVue> commandes(LocataireId locataire, CriteresCommandes criteres, Pagination pagination);

    /** La commande et ses lignes (au plus 500) ; vide pour une commande inconnue ou d'un autre tenant. */
    Optional<CommandeDetailVue> commande(LocataireId locataire, CommandeId commande);
}
