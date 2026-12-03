package ca.vinaitsolution.vinafoodservice.identite.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeInvitation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.ReferenceExterne;

/** Acceptation d'une invitation par la personne que le fournisseur vient d'authentifier. */
public record AccepterInvitationCommande(LocataireId locataire, ReferenceExterne reference, CodeInvitation code) {
}
