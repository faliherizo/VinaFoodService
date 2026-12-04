package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Journée thématique (bar à pâtes…) : valeur du catalogue que le tenant a désigné, référence logique vers referentiel. */
public record JourneeThematiqueId(UUID valeur) {

    public JourneeThematiqueId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
