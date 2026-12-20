package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;

import java.util.Objects;
import java.util.UUID;

/**
 * Abonné aux avis d'alertes (VF-50, ADR 0178) : le sujet stable d'une personne (jamais son nom ni son adresse), ou l'identifiant
 * d'un rôle du tenant, dont chaque membre actif est avisé.
 */
public record Abonne(NatureAbonne nature, String reference) {

    /** Longueur d'un sujet du fournisseur d'identité, comme les colonnes d'auteur. */
    public static final int REFERENCE_MAX = 255;

    public Abonne {
        Objects.requireNonNull(nature, "nature");
        Objects.requireNonNull(reference, "reference");
        if (reference.isBlank() || reference.length() > REFERENCE_MAX) {
            throw new IllegalArgumentException("référence d'abonné vide ou trop longue");
        }
        if (nature == NatureAbonne.ROLE) {
            UUID.fromString(reference);
        }
    }

    public static Abonne utilisateur(Acteur acteur) {
        return new Abonne(NatureAbonne.UTILISATEUR, acteur.sujet());
    }

    public static Abonne role(UUID role) {
        return new Abonne(NatureAbonne.ROLE, role.toString());
    }

    public boolean estRole() {
        return nature == NatureAbonne.ROLE;
    }

    /** @throws IllegalStateException si l'abonné est une personne */
    public UUID role() {
        if (!estRole()) {
            throw new IllegalStateException("l'abonné n'est pas un rôle");
        }
        return UUID.fromString(reference);
    }
}
