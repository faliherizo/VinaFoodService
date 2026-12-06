package ca.vinaitsolution.vinafoodservice.inventaire.application.validator;

import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.BornesQuantite;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.QuantiteSaisie;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Quantité saisie → quantité dans l'unité principale de la denrée (ADR 0103, ADR 0108) : bornes de la saisie, unité convertible,
 * bornes encore tenues après la conversion. Chaque refus s'ajoute aux erreurs, sur son champ.
 */
public final class QuantiteValidation {

    public static final String UNITE_INCONVERTIBLE = "inventaire.unite.inconvertible";

    private QuantiteValidation() {
    }

    /** Vide si la saisie est refusée (erreur ajoutée) ou si la denrée est inconnue (erreur déjà rapportée par l'appelant). */
    public static Optional<BigDecimal> enUnitePrincipale(Optional<DenreeInventaireVue> denree, QuantiteSaisie saisie,
                                                         Predicate<Optional<BigDecimal>> bornes, ErreursValidation erreurs) {
        if (!bornes.test(saisie.valeur())) {
            erreurs.ajouter("quantite", BornesQuantite.QUANTITE_INVALIDE);
            return Optional.empty();
        }
        if (denree.isEmpty()) {
            return Optional.empty();
        }
        Optional<BigDecimal> convertie = saisie.unite()
                .flatMap(unite -> denree.get().conversions().enUnitePrincipale(saisie.valeur().orElseThrow(), unite));
        if (convertie.isEmpty()) {
            erreurs.ajouter("uniteId", UNITE_INCONVERTIBLE);
        } else if (!bornes.test(convertie)) {
            erreurs.ajouter("quantite", BornesQuantite.QUANTITE_INVALIDE);
            return Optional.empty();
        }
        return convertie;
    }
}
