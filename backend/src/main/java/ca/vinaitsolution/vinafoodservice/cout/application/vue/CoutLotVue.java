package ca.vinaitsolution.vinafoodservice.cout.application.vue;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Coût d'une recette (ou d'une variante) et de son lot mis à l'échelle (VF-88, EF-05, EF-08) : les portions à produire et leur coût,
 * au cent, dans la devise du coût ; un coût partiel donne un lot partiel (un minimum).
 */
public record CoutLotVue(CoutRecetteVue cout, int portions, BigDecimal coutLot) {

    public CoutLotVue {
        Objects.requireNonNull(cout, "cout");
        Objects.requireNonNull(coutLot, "coutLot");
    }
}
