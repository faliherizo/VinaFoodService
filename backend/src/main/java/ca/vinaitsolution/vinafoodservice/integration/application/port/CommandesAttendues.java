package ca.vinaitsolution.vinafoodservice.integration.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.CommandeAttendueVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.CommandeRechercheeVue;

import java.util.Optional;

/**
 * Port publié par le module integration et implémenté par l'approvisionnement (VF-28, EF-41) : la commande envoyée qu'un avis de
 * livraison annonce, et ses lignes. Aucune portée d'utilisateur n'est appliquée : l'appelant vérifie la sienne.
 */
public interface CommandesAttendues {

    /** Vide si ce numéro ne désigne aucune commande envoyée à ce fournisseur dans le tenant. */
    Optional<CommandeAttendueVue> commande(LocataireId locataire, CommandeRechercheeVue recherche);
}
