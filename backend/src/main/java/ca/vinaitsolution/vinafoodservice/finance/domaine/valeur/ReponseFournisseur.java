package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.util.Objects;
import java.util.Optional;

/** Réponse du fournisseur à une demande émise, consignée par le donneur d'ordre : qui l'a consignée, quand, acceptée ou refusée (motif). */
public record ReponseFournisseur(Acte acte, boolean estAcceptee, Optional<Justification> motifRefus) {

    public ReponseFournisseur {
        Objects.requireNonNull(acte, "acte");
        Objects.requireNonNull(motifRefus, "motifRefus");
    }
}
