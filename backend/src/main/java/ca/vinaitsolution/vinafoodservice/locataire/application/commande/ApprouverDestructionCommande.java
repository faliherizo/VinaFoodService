package ca.vinaitsolution.vinafoodservice.locataire.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

public record ApprouverDestructionCommande(LocataireId locataire, Acteur approbateur) {
}
