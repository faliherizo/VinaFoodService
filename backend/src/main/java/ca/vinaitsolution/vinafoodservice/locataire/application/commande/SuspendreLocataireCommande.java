package ca.vinaitsolution.vinafoodservice.locataire.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

public record SuspendreLocataireCommande(LocataireId locataire, String motif) {
}
