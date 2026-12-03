package ca.vinaitsolution.vinafoodservice.organisation.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Description;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.UniteId;

import java.util.Objects;

/** Unité de soins d'une installation ; créée seulement par {@link Installation#ouvrirUnite}. */
public record Unite(UniteId id, LocataireId locataire, InstallationId installation, Description description) {

    public Unite {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(installation, "installation");
        Objects.requireNonNull(description, "description");
    }
}
