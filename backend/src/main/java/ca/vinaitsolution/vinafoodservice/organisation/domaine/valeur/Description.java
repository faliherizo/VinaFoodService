package ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur;

import java.util.Objects;

/** Code et nom d'une structure (région, site, lieu de stockage) ou d'une organisation partenaire. */
public record Description(CodeStructure code, NomStructure nom) {

    public Description {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(nom, "nom");
    }
}
