package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/**
 * Résultat du contrôle d'une ligne de facture : la denrée, le verdict, les facteurs (absents si le contrôle est suspendu ou sans prix),
 * la tolérance en pourcentage appliquée et l'écart signé au cent (seules les composantes hors tolérance pour un écart à demander).
 */
public record LigneControlee(LigneFacture ligne, StatutLigneControlee statut, Optional<FacteursEcart> facteurs,
                             BigDecimal tolerancePourcentage, BigDecimal ecart) {

    public LigneControlee {
        Objects.requireNonNull(ligne, "ligne");
        Objects.requireNonNull(statut, "statut");
        Objects.requireNonNull(facteurs, "facteurs");
        Objects.requireNonNull(tolerancePourcentage, "tolerancePourcentage");
        Objects.requireNonNull(ecart, "ecart");
    }

    /** La demande qu'appelle un écart hors tolérance : crédit ou charge ; aucune autrement. */
    public Optional<NatureAjustement> suite() {
        return statut == StatutLigneControlee.EN_ECART ? NatureAjustement.de(ecart) : Optional.empty();
    }
}
