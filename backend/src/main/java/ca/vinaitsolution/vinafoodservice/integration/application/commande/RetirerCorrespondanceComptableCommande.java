package ca.vinaitsolution.vinafoodservice.integration.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Retire la correspondance d'un code comptable (VF-27). */
public record RetirerCorrespondanceComptableCommande(LocataireId locataire, String type, String code, Acteur auteur) {
}
