package ca.vinaitsolution.vinafoodservice.approvisionnement.application.port;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeRecuePublieeVue;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Port publié aux autres modules (VF-21, contrôle des prix facturés ; EF-41, EF-43) : une commande envoyée, ses lignes (prix figé
 * de la commande, article retenu) et sa réception — attestée ou non, jour de livraison, quantité gardée de chaque denrée. Aucune
 * portée d'utilisateur n'est appliquée : le lecteur vérifie la sienne. Identifiants bruts : aucun type du module ne traverse.
 */
public interface ReceptionsPubliees {

    /** Au plus {@value #COMMANDES_MAX} commandes par lecture. */
    int COMMANDES_MAX = 300;

    /** La commande envoyée ou confirmée de ce numéro ; vide si elle est inconnue, d'un autre tenant, pas encore envoyée ou annulée. */
    Optional<CommandeRecuePublieeVue> commande(LocataireId locataire, String numero);

    /**
     * Les commandes émises parmi celles-ci, annulées après l'envoi comprises ({@code estAnnulee}, VF-92).
     *
     * @throws IllegalArgumentException au-delà de {@value #COMMANDES_MAX} commandes (jamais une liste tronquée)
     */
    @LectureComposeeBornee(borne = "≤ 300 commandes ; deux requêtes, en-têtes puis lignes (≤ 300 × 200)")
    List<CommandeRecuePublieeVue> commandes(LocataireId locataire, Set<UUID> commandes);
}
