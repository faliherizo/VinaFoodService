package ca.vinaitsolution.vinafoodservice.notification.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.ReferenceAvis;

import java.util.Objects;
import java.util.Optional;

/**
 * Prépare une notification d'un type pour une adresse précise, connue de l'événement (et non des destinataires désignés) ; la langue
 * choisie par le destinataire ({@code fr-CA}, {@code en-CA}) rend le courriel unilingue (VF-59), sinon il est bilingue ; la référence
 * de l'objet annoncé (VF-92) permet d'en signaler l'échec.
 */
public record AdresserNotificationCommande(LocataireId locataire, String type, String adresse, Optional<String> langue,
                                           Optional<ReferenceAvis> reference) {

    public AdresserNotificationCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(adresse, "adresse");
        Objects.requireNonNull(langue, "langue");
        Objects.requireNonNull(reference, "reference");
    }

    public AdresserNotificationCommande(LocataireId locataire, String type, String adresse) {
        this(locataire, type, adresse, Optional.empty(), Optional.empty());
    }

    public AdresserNotificationCommande(LocataireId locataire, String type, String adresse, Optional<String> langue) {
        this(locataire, type, adresse, langue, Optional.empty());
    }

    /** Avis d'un objet suivi (une commande, VF-92) : son échec définitif est signalé à son module. */
    public static AdresserNotificationCommande referencee(LocataireId locataire, String type, String adresse, ReferenceAvis reference) {
        return new AdresserNotificationCommande(locataire, type, adresse, Optional.empty(), Optional.of(reference));
    }
}
