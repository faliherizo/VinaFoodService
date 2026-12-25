package ca.vinaitsolution.vinafoodservice.integration.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.BonAEnvoyerVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.BonsDepassesVue;

/**
 * Port publié par le module integration à l'approvisionnement (VF-28, EF-37) : un bon validé entre dans la boîte d'envoi, dans la
 * transaction de la validation, si le fournisseur a un connecteur actif qui envoie les bons ; sinon rien (le portail et le courriel
 * suffisent). Rejouer le même bon ne programme pas un second envoi.
 */
public interface EnvoisBons {

    /** Borne supérieure de {@link BonsDepassesVue#jusqua()} : au-delà du dernier avenant possible (99). */
    int TOUS = 100;

    void programmer(LocataireId locataire, BonAEnvoyerVue bon);

    /**
     * Renvoi demandé par l'approvisionnement (VF-92) : l'envoi abandonné de ce bon repart pour un cycle d'essais ; s'il n'a jamais été
     * programmé, il l'est (connecteur actif qui envoie les bons) ; un envoi en attente ou réussi n'est pas touché.
     */
    void relancer(LocataireId locataire, BonAEnvoyerVue bon);

    /**
     * Bons dépassés (VF-92) : les envois non accusés des bons de la commande antérieurs à l'avenant {@code jusqua} (exclu) sont
     * retirés ; une annulation passe le dernier avenant de la commande + 1, ce qui les retire tous sans lire les bons inexistants.
     */
    void retirer(LocataireId locataire, BonsDepassesVue bons);
}
