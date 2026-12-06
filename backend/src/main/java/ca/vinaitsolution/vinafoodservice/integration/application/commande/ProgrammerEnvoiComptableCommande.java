package ca.vinaitsolution.vinafoodservice.integration.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EcritureComptableVue;

/** Programme l'envoi d'un fait au système comptable, dans la transaction qui le crée (VF-27). */
public record ProgrammerEnvoiComptableCommande(LocataireId locataire, EcritureComptableVue ecriture) {
}
