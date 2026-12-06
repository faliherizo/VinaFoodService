package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;

/**
 * Besoin d'une denrée sur la période, en unité principale (EF-36) : quantité demandée par les menus (somme des contributions),
 * stock disponible, quantité en attente et besoin net, jamais négatif. Un besoin est partiel si au moins un ingrédient de la denrée
 * ne se convertit pas dans l'unité principale : sa quantité est alors un minimum (« au moins »), jamais complétée par zéro.
 */
public record Besoin(DenreeId denree, String nom, UniteId unite, Quantites quantites, List<Contribution> contributions,
                     boolean estPartiel) {

    /** Échelle des quantités publiées (millièmes de l'unité principale). */
    public static final int ECHELLE = 3;

    /** Quantités du besoin, arrondies au millième. */
    public record Quantites(BigDecimal menus, BigDecimal stock, BigDecimal enAttente) {

        public Quantites {
            menus = arrondir(menus);
            stock = arrondir(stock);
            enAttente = arrondir(enAttente);
        }

        /** Menus − stock − en attente, jamais négatif. */
        public BigDecimal net() {
            return menus.subtract(stock).subtract(enAttente).max(BigDecimal.ZERO.setScale(ECHELLE));
        }
    }

    public Besoin {
        Objects.requireNonNull(denree, "denree");
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(unite, "unite");
        Objects.requireNonNull(quantites, "quantites");
        contributions = List.copyOf(contributions);
    }

    public BigDecimal net() {
        return quantites.net();
    }

    static BigDecimal arrondir(BigDecimal quantite) {
        return quantite.setScale(ECHELLE, RoundingMode.HALF_UP);
    }
}
