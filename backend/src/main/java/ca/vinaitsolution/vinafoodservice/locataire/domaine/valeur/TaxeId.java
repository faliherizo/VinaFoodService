package ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'une taxe de la plateforme (MT-10 c). */
public record TaxeId(UUID valeur) {

    public TaxeId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
