package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'une correspondance groupe d'annuaire → rôle du tenant. */
public record CorrespondanceGroupeId(UUID valeur) {

    public CorrespondanceGroupeId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
