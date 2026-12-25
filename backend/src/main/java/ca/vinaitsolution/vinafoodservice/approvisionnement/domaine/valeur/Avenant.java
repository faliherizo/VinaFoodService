package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.util.List;
import java.util.Objects;

/**
 * Avenant au bon d'une commande envoyée (VF-92, EF-37 ; ADR 0206) : numéro (1 à {@value #NUMERO_MAX}), motif, qui et quand, et les
 * lignes changées (avant, après). En ajout seul : l'historique d'une commande est la suite de ses avenants.
 */
public record Avenant(AvenantId id, int numero, MotifAvenant motif, Acte acte, List<ChangementAvenant> changements) {

    public static final int NUMERO_MAX = 99;

    public Avenant {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(motif, "motif");
        Objects.requireNonNull(acte, "acte");
        changements = List.copyOf(changements);
        if (numero < 1 || numero > NUMERO_MAX || changements.isEmpty()) {
            throw new IllegalArgumentException("Avenant de 1 à " + NUMERO_MAX + ", avec au moins un changement");
        }
    }
}
