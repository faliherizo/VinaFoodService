package ca.vinaitsolution.vinafoodservice.identite.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Réglage de la connexion locale du tenant par l'administrateur des accès (EF-30, ADR 0039). */
public record DefinirParametresConnexionLocaleCommande(LocataireId locataire, boolean estActive, int essaisMaximum,
                                                       int verrouillageMinutes, int validiteLienMinutes, int longueurMinimale) {
}
