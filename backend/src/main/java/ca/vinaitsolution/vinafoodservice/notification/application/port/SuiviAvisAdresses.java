package ca.vinaitsolution.vinafoodservice.notification.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.notification.application.vue.AvisEnEchecVue;

/**
 * Suivi des avis adressés à un objet (VF-92) : l'échec définitif d'un avis référencé est signalé au module de l'objet (une commande
 * dont le bon n'a pas pu être annoncé au fournisseur). Rien n'est signalé pour un type que le module ne suit pas.
 */
public interface SuiviAvisAdresses {

    /** Aucun suivi (expédition sans module à prévenir). */
    SuiviAvisAdresses AUCUN = (locataire, avis) -> {
    };

    void echec(LocataireId locataire, AvisEnEchecVue avis);
}
