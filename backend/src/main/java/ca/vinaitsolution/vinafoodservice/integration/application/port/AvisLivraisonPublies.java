package ca.vinaitsolution.vinafoodservice.integration.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.AvisDetailVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.CommandeAviseeVue;

import java.util.Optional;

/**
 * Port publié par le module integration à l'approvisionnement (VF-53, EF-41 ; ADR 0158 complété) : l'avis de livraison le plus récent
 * rattaché à une commande, comparé à elle (écarts expliqués, lot et péremption annoncés), que la réception propose à la saisie.
 * Aucune portée d'utilisateur n'est appliquée : l'appelant ne le demande que pour une commande qu'il voit déjà.
 */
public interface AvisLivraisonPublies {

    /** Vide si aucun avis n'est rattaché à cette commande dans le tenant. */
    Optional<AvisDetailVue> dernierPourCommande(LocataireId locataire, CommandeAviseeVue commande);
}
