package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

/** Résultat d'une stratégie de recommandation : propositions (meilleur gain d'abord), surplus sans réemploi, facteurs d'ensemble. */
public record Recommandations(List<Proposition> propositions, List<ReemploiIntrouvable> introuvables, List<Facteur> facteurs) {

    /** Propositions rendues au plus par lecture (ADR 0143). */
    public static final int PROPOSITIONS_MAX = 20;

    public Recommandations {
        propositions = List.copyOf(propositions);
        introuvables = List.copyOf(introuvables);
        facteurs = List.copyOf(facteurs);
    }

    /** Propositions par gain décroissant puis par repas, au plus {@value #PROPOSITIONS_MAX}. */
    public static List<Proposition> meilleures(List<Proposition> propositions) {
        return propositions.stream().sorted(Comparator.comparing(Proposition::gain).reversed()
                        .thenComparing(proposition -> proposition.repas().date()).thenComparing(proposition -> proposition.repas().repas())
                        .thenComparing(Proposition::cle))
                .limit(PROPOSITIONS_MAX).toList();
    }

    /** Sans les propositions déjà décidées (acceptées ou refusées) : un refus les écarte des lectures suivantes (ADR 0104). */
    public Recommandations sauf(Set<String> decidees) {
        return new Recommandations(propositions.stream().filter(proposition -> !decidees.contains(proposition.cle())).toList(),
                introuvables, facteurs);
    }
}
