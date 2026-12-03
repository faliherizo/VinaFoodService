package ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Type d'une installation : valeur du catalogue que le tenant a désigné (MT-04), jamais une énumération. */
public record TypeInstallationId(UUID valeur) {

    public TypeInstallationId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
