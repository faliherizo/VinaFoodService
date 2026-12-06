package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/**
 * Mouvement demandé : denrée, nature, quantité signée dans l'unité principale, coût entrant (exigé pour une entrée), et sa
 * justification — un motif saisi ou une origine.
 */
public record DemandeMouvement(DenreeId denree, NatureMouvement nature, BigDecimal quantite, UniteId unite,
                               Optional<BigDecimal> coutEntrant, Justification justification) {

    public DemandeMouvement {
        Objects.requireNonNull(denree, "denree");
        Objects.requireNonNull(nature, "nature");
        Objects.requireNonNull(quantite, "quantite");
        Objects.requireNonNull(unite, "unite");
        Objects.requireNonNull(coutEntrant, "coutEntrant");
        Objects.requireNonNull(justification, "justification");
    }

    /** Motif saisi et origine ; un ajustement porte l'un ou l'autre. */
    public record Justification(Optional<Motif> motif, Optional<OrigineMouvement> origine) {

        public Justification {
            Objects.requireNonNull(motif, "motif");
            Objects.requireNonNull(origine, "origine");
        }

        public static Justification parMotif(Motif motif) {
            return new Justification(Optional.of(motif), Optional.empty());
        }

        public static Justification parOrigine(OrigineMouvement origine) {
            return new Justification(Optional.empty(), Optional.of(origine));
        }
    }
}
