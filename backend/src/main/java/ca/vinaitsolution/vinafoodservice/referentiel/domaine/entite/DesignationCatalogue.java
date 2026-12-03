package ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CatalogueId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.RoleCatalogue;

import java.util.Objects;

/** Catalogue que le tenant désigne pour un rôle (ST-13 bis) : au plus un par rôle et par tenant. */
public record DesignationCatalogue(LocataireId locataire, RoleCatalogue role, CatalogueId catalogue) {

    public DesignationCatalogue {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(role, "role");
        Objects.requireNonNull(catalogue, "catalogue");
    }
}
