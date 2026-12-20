package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Mesure d'un indicateur (EF-60, ADR 0104) : valeur, valeur de la période comparée, montant minimal (une donnée manquait, jamais
 * comptée à zéro en silence), facteurs publiés qui l'expliquent, valeur de chaque site compté et, pour des montants d'une autre
 * source que les coûts, leur devise (VF-52 : devise de tenue des budgets).
 */
public record MesureIndicateur(Valeurs valeurs, List<Facteur> facteurs, Map<UUID, BigDecimal> parSite, Optional<String> devise) {

    /** Valeur (vide : rien à mesurer, ex. coût par portion sans portion servie), valeur comparée, montant minimal. */
    public record Valeurs(Optional<BigDecimal> valeur, Optional<BigDecimal> comparee, boolean estPartiel) {

        public Valeurs {
            Objects.requireNonNull(valeur, "valeur");
            Objects.requireNonNull(comparee, "comparee");
        }

        public static Valeurs de(BigDecimal valeur) {
            return new Valeurs(Optional.of(valeur), Optional.empty(), false);
        }
    }

    /** Facteur publié : code stable et valeur. */
    public record Facteur(String code, BigDecimal valeur) {

        public Facteur {
            Objects.requireNonNull(code, "code");
            Objects.requireNonNull(valeur, "valeur");
        }
    }

    public MesureIndicateur {
        Objects.requireNonNull(valeurs, "valeurs");
        facteurs = List.copyOf(facteurs);
        parSite = Map.copyOf(parSite);
        Objects.requireNonNull(devise, "devise");
    }

    /** Mesure sans devise propre : ses montants sont ceux des coûts. */
    public MesureIndicateur(Valeurs valeurs, List<Facteur> facteurs, Map<UUID, BigDecimal> parSite) {
        this(valeurs, facteurs, parSite, Optional.empty());
    }

    /** Somme des valeurs des sites : le total d'un décompte ou d'une valeur additive (stock, commandes, présences). */
    public static MesureIndicateur somme(Map<UUID, BigDecimal> parSite, List<Facteur> facteurs) {
        BigDecimal total = parSite.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return new MesureIndicateur(Valeurs.de(total), facteurs, parSite);
    }
}
