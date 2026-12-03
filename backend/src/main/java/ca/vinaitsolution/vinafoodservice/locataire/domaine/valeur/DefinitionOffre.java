package ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur;

import java.util.Objects;

/** Contenu modifiable d'une offre : son code, lui, ne change jamais. */
public record DefinitionOffre(NomOffre nom, CompositionOffre composition, QuotaLicences quota) {

    public DefinitionOffre {
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(composition, "composition");
        Objects.requireNonNull(quota, "quota");
    }
}
