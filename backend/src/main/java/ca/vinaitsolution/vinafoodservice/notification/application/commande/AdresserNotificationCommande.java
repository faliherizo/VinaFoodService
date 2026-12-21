package ca.vinaitsolution.vinafoodservice.notification.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.Optional;

/**
 * Prépare une notification d'un type pour une adresse précise, connue de l'événement (et non des destinataires désignés) ; la langue
 * choisie par le destinataire ({@code fr-CA}, {@code en-CA}) rend le courriel unilingue (VF-59), sinon il est bilingue.
 */
public record AdresserNotificationCommande(LocataireId locataire, String type, String adresse, Optional<String> langue) {

    public AdresserNotificationCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(adresse, "adresse");
        Objects.requireNonNull(langue, "langue");
    }

    public AdresserNotificationCommande(LocataireId locataire, String type, String adresse) {
        this(locataire, type, adresse, Optional.empty());
    }
}
