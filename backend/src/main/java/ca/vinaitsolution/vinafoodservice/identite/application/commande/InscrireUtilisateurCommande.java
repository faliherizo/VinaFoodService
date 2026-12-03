package ca.vinaitsolution.vinafoodservice.identite.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

public record InscrireUtilisateurCommande(LocataireId locataire, String sujet, String nomAffiche) {
}
