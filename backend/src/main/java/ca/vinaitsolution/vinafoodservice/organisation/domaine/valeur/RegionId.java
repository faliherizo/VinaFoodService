package ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'une région du tenant. */
public record RegionId(UUID valeur) {

    /** Code d'erreur d'une région désignée qui n'existe pas dans le tenant (création et modification d'un site). */
    public static final String INCONNUE = "organisation.installation.region-inconnue";

    public RegionId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
