package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.util.Objects;

/** Annulation d'une commande (VF-92) : motif, qui et quand. */
public record Annulation(MotifAnnulation motif, Acte acte) {

    public Annulation {
        Objects.requireNonNull(motif, "motif");
        Objects.requireNonNull(acte, "acte");
    }
}
