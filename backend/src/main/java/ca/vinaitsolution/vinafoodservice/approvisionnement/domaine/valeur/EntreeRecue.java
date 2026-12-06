package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Ce qu'une réception attestée met en inventaire pour une denrée (EF-42) : quantité gardée en unité principale, coût par unité
 * principale (prix figé de la commande ou de la substitution) et date de péremption reçue, s'il y en a une.
 */
public record EntreeRecue(DenreeId denree, Quantite quantite, BigDecimal coutUnitaire, Optional<LocalDate> peremption) {

    /** Quantité positive et son unité principale. */
    public record Quantite(BigDecimal valeur, UniteId unite) {

        public Quantite {
            Objects.requireNonNull(valeur, "valeur");
            Objects.requireNonNull(unite, "unite");
        }
    }

    public EntreeRecue {
        Objects.requireNonNull(denree, "denree");
        Objects.requireNonNull(quantite, "quantite");
        Objects.requireNonNull(coutUnitaire, "coutUnitaire");
        Objects.requireNonNull(peremption, "peremption");
    }
}
