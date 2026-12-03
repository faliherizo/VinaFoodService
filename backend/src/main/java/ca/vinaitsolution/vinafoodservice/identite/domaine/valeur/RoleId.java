package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

public record RoleId(UUID valeur) {

    public RoleId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
