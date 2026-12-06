package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.util.Objects;

/** Constat d'un article et sa saisie (qui, quand) : le journal en ajout seul en garde chaque version, le dernier fait foi. */
public record ConstatSaisi(DenreeId denree, ConstatArticle constat, Acte saisie) {

    public ConstatSaisi {
        Objects.requireNonNull(denree, "denree");
        Objects.requireNonNull(constat, "constat");
        Objects.requireNonNull(saisie, "saisie");
    }
}
