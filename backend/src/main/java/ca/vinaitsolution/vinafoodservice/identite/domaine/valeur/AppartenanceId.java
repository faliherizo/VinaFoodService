package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Une période d'appartenance d'un utilisateur à une organisation (ADR 0201). */
public record AppartenanceId(UUID valeur) {

    public AppartenanceId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
