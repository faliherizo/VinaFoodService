package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Ligne d'un transfert : rang, objet, quantité envoyée, valorisation (estimée à l'envoi, figée à l'expédition), quantité reçue, connue
 * à la réception, et parts de lots (VF-58, ADR 0185) — désignées à l'envoi, puis celles réellement sorties à l'expédition ; leur somme
 * ne dépasse jamais la quantité envoyée, le reste voyage hors lot.
 */
public record LigneTransfert(int rang, ObjetTransfere objet, Quantite quantite, Valorisation valorisation,
                             Optional<Quantite> quantiteRecue, List<LotTransfere> lots) {

    public LigneTransfert {
        Objects.requireNonNull(objet, "objet");
        Objects.requireNonNull(quantite, "quantite");
        Objects.requireNonNull(valorisation, "valorisation");
        Objects.requireNonNull(quantiteRecue, "quantiteRecue");
        lots = List.copyOf(lots);
        if (total(lots).compareTo(quantite.valeur()) > 0) {
            throw new IllegalArgumentException("les lots d'une ligne ne dépassent pas sa quantité");
        }
    }

    public LigneTransfert valoriser(Valorisation figee) {
        return new LigneTransfert(rang, objet, quantite, figee, quantiteRecue, lots);
    }

    /** Valeur figée et lots réellement sortis à l'expédition. */
    public LigneTransfert expedier(SortieLigne sortie) {
        return new LigneTransfert(rang, objet, quantite, sortie.valorisation(), quantiteRecue, sortie.lots());
    }

    public LigneTransfert recevoir(Quantite recue) {
        return new LigneTransfert(rang, objet, quantite, valorisation, Optional.of(recue), lots);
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

    /**
     * Lots reçus (ADR 0185) : un manque se retire d'abord de la part hors lot, puis des derniers lots sortis ; la quantité reçue
     * remplit donc les lots dans l'ordre de la sortie (premier périmé d'abord). Vide avant la réception.
     */
    public List<LotTransfere> lotsRecus() {
        BigDecimal reste = quantiteRecue.map(Quantite::valeur).orElse(BigDecimal.ZERO).min(total(lots));
        List<LotTransfere> recus = new ArrayList<>();
        for (LotTransfere lot : lots) {
            BigDecimal pris = reste.min(lot.quantite().valeur());
            if (pris.signum() > 0) {
                recus.add(lot.pour(new Quantite(pris)));
            }
            reste = reste.subtract(pris);
        }
        return List.copyOf(recus);
    }

    private static BigDecimal total(List<LotTransfere> lots) {
        return lots.stream().map(lot -> lot.quantite().valeur()).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
