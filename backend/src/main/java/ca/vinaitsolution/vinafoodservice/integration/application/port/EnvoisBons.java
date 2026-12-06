package ca.vinaitsolution.vinafoodservice.integration.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.BonAEnvoyerVue;

/**
 * Port publié par le module integration à l'approvisionnement (VF-28, EF-37) : un bon validé entre dans la boîte d'envoi, dans la
 * transaction de la validation, si le fournisseur a un connecteur actif qui envoie les bons ; sinon rien (le portail et le courriel
 * suffisent). Rejouer le même bon ne programme pas un second envoi.
 */
public interface EnvoisBons {

    void programmer(LocataireId locataire, BonAEnvoyerVue bon);
}
