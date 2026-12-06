package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'un envoi de bon par API (VF-28). */
public record EnvoiBonId(UUID valeur) {

    public EnvoiBonId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
