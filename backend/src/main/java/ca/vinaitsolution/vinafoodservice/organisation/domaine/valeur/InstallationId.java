package ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

public record InstallationId(UUID valeur) {

    public InstallationId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
