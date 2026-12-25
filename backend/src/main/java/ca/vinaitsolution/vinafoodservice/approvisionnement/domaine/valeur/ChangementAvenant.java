package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.util.Objects;

/** Quantité commandée d'une denrée avant et après un avenant (VF-92) ; elles diffèrent. */
public record ChangementAvenant(DenreeId denree, QuantiteCommandee avant, QuantiteCommandee apres) {

    public ChangementAvenant {
        Objects.requireNonNull(denree, "denree");
        Objects.requireNonNull(avant, "avant");
        Objects.requireNonNull(apres, "apres");
        if (avant.valeur().compareTo(apres.valeur()) == 0) {
            throw new IllegalArgumentException("Un changement d'avenant change la quantité");
        }
    }
}
