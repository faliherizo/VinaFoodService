package ca.vinaitsolution.vinafoodservice.notification.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Prépare une notification d'un type pour une adresse précise, connue de l'événement (et non des destinataires désignés). */
public record AdresserNotificationCommande(LocataireId locataire, String type, String adresse) {

    public AdresserNotificationCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(adresse, "adresse");
    }
}
