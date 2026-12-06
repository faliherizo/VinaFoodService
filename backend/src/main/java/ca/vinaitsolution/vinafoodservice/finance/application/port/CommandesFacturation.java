package ca.vinaitsolution.vinafoodservice.finance.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CommandeFactureeVue;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Couche anticorruption vers l'approvisionnement (VF-21 ; EF-41) : une commande envoyée, ses lignes et sa réception. Aucun type de
 * l'approvisionnement ne traverse la frontière.
 */
public interface CommandesFacturation {

    int COMMANDES_MAX = 300;

    /** La commande envoyée de ce numéro ; vide si elle est inconnue ou pas encore envoyée. */
    Optional<CommandeFactureeVue> commande(LocataireId locataire, String numero);

    @LectureComposeeBornee(borne = "≤ 300 commandes, celles des factures d'une semaine contrôlée")
    List<CommandeFactureeVue> commandes(LocataireId locataire, Set<UUID> commandes);
}
