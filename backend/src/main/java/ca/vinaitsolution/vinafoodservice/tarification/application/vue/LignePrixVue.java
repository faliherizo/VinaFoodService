package ca.vinaitsolution.vinafoodservice.tarification.application.vue;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/** Ligne d'une liste de prix : saisie, article reconnu, ancien et nouveau prix, variation signée, statut, erreurs et motif du rejet. */
public record LignePrixVue(int numero, String codeProduit, String prixSaisi, Optional<ArticleLigneVue> article, Optional<BigDecimal> ancienPrix, Optional<BigDecimal> prix, Optional<BigDecimal> variation, String statut, List<ErreurLigneVue> erreurs, Optional<String> motif) {

    public LignePrixVue {
        erreurs = List.copyOf(erreurs);
    }
}
