package ca.vinaitsolution.vinafoodservice.inventaire.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.EtatInventairePublieVue;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Port publié aux autres modules (VF-25, tableaux de bord) : l'état de l'inventaire de chaque site demandé — valeur (EF-31), denrées
 * en stock et denrées à surveiller, comme la synthèse du site. Un site sans mouvement, inconnu ou d'un autre tenant vaut zéro. Aucune
 * portée d'utilisateur n'est appliquée : le lecteur vérifie la sienne.
 */
public interface InventairesPublies {

    /** Au plus {@value #SITES_MAX} sites par lecture. */
    int SITES_MAX = 200;

    /** @throws IllegalArgumentException au-delà de {@value #SITES_MAX} sites (jamais une liste tronquée) */
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 6 000 positions et derniers comptes")
    List<EtatInventairePublieVue> etats(LocataireId locataire, Set<UUID> sites);
}
