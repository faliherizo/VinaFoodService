package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.util.Objects;

/** Solde explicite du reliquat d'une commande (VF-91) : son motif, qui l'a soldé et quand. */
public record SoldeReliquat(MotifSoldeReliquat motif, Acte par) {

    public SoldeReliquat {
        Objects.requireNonNull(motif, "motif");
        Objects.requireNonNull(par, "par");
    }
}
