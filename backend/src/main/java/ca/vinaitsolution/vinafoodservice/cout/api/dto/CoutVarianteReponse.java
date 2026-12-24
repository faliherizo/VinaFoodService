package ca.vinaitsolution.vinafoodservice.cout.api.dto;

import java.math.BigDecimal;

/**
 * Coût d'une version de recette, variante comprise (VF-88, EF-02, EF-08), et de son lot mis à l'échelle (EF-05) : partiel, le coût
 * du lot est un minimum, comme celui de la recette.
 */
public record CoutVarianteReponse(CoutRecetteReponse cout, LotCout lot) {

    /** Portions à produire et leur coût, au cent, dans la devise du coût. */
    public record LotCout(int portions, BigDecimal cout) {
    }
}
