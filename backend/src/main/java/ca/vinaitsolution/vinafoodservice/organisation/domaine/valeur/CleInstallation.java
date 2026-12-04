package ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Clé d'un site : son tenant et son identifiant, comme en base ({@code (locataire_id, id)}, ADR 0004). */
public record CleInstallation(LocataireId locataire, InstallationId id) {
    public CleInstallation {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(id, "id");
    }
}
