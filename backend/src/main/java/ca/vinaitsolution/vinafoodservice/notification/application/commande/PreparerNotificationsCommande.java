package ca.vinaitsolution.vinafoodservice.notification.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

public record PreparerNotificationsCommande(LocataireId locataire, String type) {
}
