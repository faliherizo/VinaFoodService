package ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'une unité de mesure : valeur du catalogue que le tenant a désigné (référence logique vers referentiel, ADR 0103). */
public record UniteId(UUID valeur) {

    public UniteId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
