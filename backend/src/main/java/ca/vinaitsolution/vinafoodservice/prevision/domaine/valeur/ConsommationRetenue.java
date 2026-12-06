package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/** Ce qu'une stratégie retient de la consommation observée : les portions par convive (vide : une), et si elle s'est repliée. */
public record ConsommationRetenue(Optional<BigDecimal> parConvive, boolean repli) {

    public ConsommationRetenue {
        Objects.requireNonNull(parConvive, "parConvive");
    }
}
