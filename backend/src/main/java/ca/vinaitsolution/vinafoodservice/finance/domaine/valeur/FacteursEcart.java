package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Facteurs publiés d'un écart (ADR 0104) : prix convenu et sa provenance, prix et quantité facturés, quantité reçue, et les deux
 * composantes de l'écart, au cent — prix (quantité facturée × (facturé − convenu)) et quantité ((facturée − reçue) × convenu).
 */
public record FacteursEcart(Prix prix, Quantites quantites, BigDecimal ecartPrix, BigDecimal ecartQuantite) {

    /** Prix convenu, sa provenance et prix facturé, par unité de commande. */
    public record Prix(BigDecimal convenu, SourcePrixConvenu source, BigDecimal facture) {

        public Prix {
            Objects.requireNonNull(convenu, "convenu");
            Objects.requireNonNull(source, "source");
            Objects.requireNonNull(facture, "facture");
        }
    }

    /** Quantités facturée et reçue, en unités de commande. */
    public record Quantites(BigDecimal facturee, BigDecimal recue) {

        public Quantites {
            Objects.requireNonNull(facturee, "facturee");
            Objects.requireNonNull(recue, "recue");
        }
    }

    public FacteursEcart {
        Objects.requireNonNull(prix, "prix");
        Objects.requireNonNull(quantites, "quantites");
        Objects.requireNonNull(ecartPrix, "ecartPrix");
        Objects.requireNonNull(ecartQuantite, "ecartQuantite");
    }
}
