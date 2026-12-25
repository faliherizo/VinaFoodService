package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.util.Objects;

/** Règle telle qu'elle a été appliquée à l'approbation d'un cycle (VF-90, EF-20 à EF-22) : son contenu et sa version d'alors. */
public record RegleFigee(RegleAppliquee regle, long version) {

    public RegleFigee {
        Objects.requireNonNull(regle, "regle");
        if (version < 0) {
            throw new IllegalArgumentException("version");
        }
    }
}
