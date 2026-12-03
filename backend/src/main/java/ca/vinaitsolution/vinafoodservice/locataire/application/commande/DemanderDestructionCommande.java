package ca.vinaitsolution.vinafoodservice.locataire.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Demande motivée, confirmée par la saisie du code du tenant. */
public record DemanderDestructionCommande(LocataireId locataire, String motif, String codeConfirmation, Acteur demandeur) {
}
