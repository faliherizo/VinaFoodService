package ca.vinaitsolution.vinafoodservice.menu.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;

/** Retrait de la journée d'exception d'un jour du cycle. */
public record RetirerJourneeExceptionCommande(LocataireId locataire, CycleId cycle, int jour) {
}
