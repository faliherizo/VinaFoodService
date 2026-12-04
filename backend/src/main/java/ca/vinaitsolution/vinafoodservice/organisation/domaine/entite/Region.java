package ca.vinaitsolution.vinafoodservice.organisation.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Description;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.RegionId;

import java.util.Objects;

/** Région du tenant : regroupe des sites (territoire, secteur d'un contrat). Aucune n'est définie par le logiciel. */
public record Region(RegionId id, LocataireId locataire, Description description) {

    public Region {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(description, "description");
    }
}
