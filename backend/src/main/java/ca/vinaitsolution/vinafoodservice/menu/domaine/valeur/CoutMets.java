package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;

/** Coût par portion d'un mets au site et à la date (VF-06) ; partiel : un minimum, un ingrédient au moins n'étant pas chiffré. */
public record CoutMets(BigDecimal coutParPortion, boolean estPartiel) {

    public CoutMets {
        Objects.requireNonNull(coutParPortion, "coutParPortion");
        if (coutParPortion.signum() < 0) {
            throw new IllegalArgumentException("Coût négatif");
        }
    }
}
