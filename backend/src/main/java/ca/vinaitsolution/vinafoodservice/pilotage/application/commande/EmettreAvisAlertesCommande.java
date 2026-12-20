package ca.vinaitsolution.vinafoodservice.pilotage.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Passage d'émission des avis d'alertes d'un tenant actif (VF-50, tâche planifiée). */
public record EmettreAvisAlertesCommande(LocataireId locataire) {

    public EmettreAvisAlertesCommande {
        Objects.requireNonNull(locataire, "locataire");
    }
}
