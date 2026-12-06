package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Ce qu'un fait (un mets servi à un repas d'un site, ou une perte) apporte à une ligne de rapport, en valeurs exactes : montants et
 * quantités (portions) des deux périodes, attribution de l'écart, lacunes (coût partiel ou manquant, perte non valorisée).
 */
public record Contribution(Montants montants, Montants quantites, Attribution attribution, Lacunes lacunes) {

    /** Valeurs des périodes A et B. */
    public record Montants(BigDecimal a, BigDecimal b) {

        public static final Montants AUCUN = new Montants(BigDecimal.ZERO, BigDecimal.ZERO);

        public Montants {
            Objects.requireNonNull(a, "a");
            Objects.requireNonNull(b, "b");
        }

        public Montants plus(Montants autres) {
            return new Montants(a.add(autres.a), b.add(autres.b));
        }
    }

    /** Montant minimal (partiel) en A ou en B ; mets non chiffrés et pertes non valorisées, comptés pour les facteurs publiés. */
    public record Lacunes(boolean partielA, boolean partielB, int metsNonChiffres, int pertesNonValorisees) {

        public static final Lacunes AUCUNE = new Lacunes(false, false, 0, 0);

        public Lacunes plus(Lacunes autres) {
            return new Lacunes(partielA || autres.partielA, partielB || autres.partielB, metsNonChiffres + autres.metsNonChiffres,
                    pertesNonValorisees + autres.pertesNonValorisees);
        }
    }

    public static final Contribution NULLE = new Contribution(Montants.AUCUN, Montants.AUCUN, Attribution.NULLE, Lacunes.AUCUNE);

    public Contribution {
        Objects.requireNonNull(montants, "montants");
        Objects.requireNonNull(quantites, "quantites");
        Objects.requireNonNull(attribution, "attribution");
        Objects.requireNonNull(lacunes, "lacunes");
    }

    public Contribution plus(Contribution autre) {
        return new Contribution(montants.plus(autre.montants), quantites.plus(autre.quantites), attribution.plus(autre.attribution),
                lacunes.plus(autre.lacunes));
    }
}
