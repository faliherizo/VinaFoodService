package ca.vinaitsolution.vinafoodservice.approvisionnement.application.port;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.SortEnvoiVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/**
 * Port publié par l'approvisionnement (VF-92, EF-37 ; ADR 0206) : le module qui annonce un bon au fournisseur (la boîte d'envoi des
 * courriels) signale l'échec définitif de son envoi. Seule une commande envoyée du tenant le consigne ; une commande inconnue, d'un
 * autre tenant ou dans un autre état est ignorée. Dans la transaction de l'appelant.
 */
public interface SortEnvoisCommandes {

    void echec(LocataireId locataire, SortEnvoiVue sort);
}
