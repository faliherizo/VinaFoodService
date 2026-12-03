package ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur;

import java.util.Objects;

/** Ce qui décrit le tenant : code, nom, langues, fuseau. */
public record ProfilLocataire(CodeLocataire code, NomLocataire nom, LanguesActives langues, FuseauHoraire fuseau) {

    public ProfilLocataire {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(langues, "langues");
        Objects.requireNonNull(fuseau, "fuseau");
    }
}
