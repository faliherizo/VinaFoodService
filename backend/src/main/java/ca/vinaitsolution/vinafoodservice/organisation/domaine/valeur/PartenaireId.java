package ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'une organisation partenaire du tenant. */
public record PartenaireId(UUID valeur) {

    public PartenaireId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
