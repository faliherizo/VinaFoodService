package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/**
 * Ligne d'un transfert : rang, objet, quantité envoyée, valorisation (estimée à l'envoi, figée à l'expédition) et quantité reçue,
 * connue à la réception.
 */
public record LigneTransfert(int rang, ObjetTransfere objet, Quantite quantite, Valorisation valorisation,
                             Optional<Quantite> quantiteRecue) {

    public LigneTransfert {
        Objects.requireNonNull(objet, "objet");
        Objects.requireNonNull(quantite, "quantite");
        Objects.requireNonNull(valorisation, "valorisation");
        Objects.requireNonNull(quantiteRecue, "quantiteRecue");
    }

    public LigneTransfert valoriser(Valorisation figee) {
        return new LigneTransfert(rang, objet, quantite, figee, quantiteRecue);
    }

    public LigneTransfert recevoir(Quantite recue) {
        return new LigneTransfert(rang, objet, quantite, valorisation, Optional.of(recue));
    }

    /** Reçu − envoyé (négatif s'il manque) ; zéro avant la réception. */
    public BigDecimal ecart() {
        return quantiteRecue.map(recue -> recue.valeur().subtract(quantite.valeur())).orElse(BigDecimal.ZERO);
    }

    /** Valeur de la quantité reçue au coût unitaire de l'expédition ; zéro avant la réception. */
    public BigDecimal valeurRecue() {
        return quantiteRecue.map(recue -> valorisation.valeurDe(recue.valeur()))
                .orElse(BigDecimal.ZERO.setScale(Valorisation.DECIMALES_MONTANT));
    }
}
