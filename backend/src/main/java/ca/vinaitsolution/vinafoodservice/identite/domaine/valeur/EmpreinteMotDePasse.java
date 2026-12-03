package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import java.util.Objects;

/** Empreinte adaptative (Argon2id, ADR 0039) d'un mot de passe : seule forme conservée ; masquée dans {@code toString()}. */
public final class EmpreinteMotDePasse {

    private final String valeur;

    public EmpreinteMotDePasse(String valeur) {
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalArgumentException("empreinte absente");
        }
        this.valeur = valeur;
    }

    public String valeur() {
        return valeur;
    }

    @Override
    public boolean equals(Object autre) {
        return autre instanceof EmpreinteMotDePasse empreinte && empreinte.valeur.equals(valeur);
    }

    @Override
    public int hashCode() {
        return Objects.hash(valeur);
    }

    @Override
    public String toString() {
        return "EmpreinteMotDePasse[***]";
    }
}
