package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'un groupe provisionné par SCIM ; c'est l'{@code id} SCIM du groupe (ADR 0111). */
public record GroupeProvisionneId(UUID valeur) {

    public GroupeProvisionneId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
