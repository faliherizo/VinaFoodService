package ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'une préfacture (MT-10 c). */
public record PrefactureId(UUID valeur) {

    public PrefactureId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
