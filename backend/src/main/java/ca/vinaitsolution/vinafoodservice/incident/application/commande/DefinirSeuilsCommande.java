package ca.vinaitsolution.vinafoodservice.incident.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Seuil (nombre de démasquages) et fenêtre en minutes ; une valeur absente est refusée sur son champ. */
public record DefinirSeuilsCommande(LocataireId locataire, Integer seuil, Integer fenetreMinutes) {
}
