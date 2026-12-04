package ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'un allergène : valeur du catalogue que le tenant a désigné (référence logique vers referentiel). */
public record AllergeneId(UUID valeur) {

    public AllergeneId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
