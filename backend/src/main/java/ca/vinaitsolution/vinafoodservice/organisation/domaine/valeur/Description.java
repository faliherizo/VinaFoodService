package ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur;

import java.util.Objects;

/** Code et nom d'une structure (région, site ou lieu de stockage). */
public record Description(CodeStructure code, NomStructure nom) {

    public Description {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(nom, "nom");
    }
}
