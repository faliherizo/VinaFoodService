package ca.vinaitsolution.vinafoodservice.finance.application.critere;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Exercice;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/** Filtre d'une liste de budgets : exercice, site, état et sites de la portée (aucun : tout le tenant). */
public record CriteresBudgets(Optional<Exercice> exercice, Optional<SiteId> site, Optional<EtatBudget> etat, Optional<Set<SiteId>> portee) {

    public static final String ETAT_INVALIDE = "finance.budget.etat-invalide";

    public CriteresBudgets {
        Objects.requireNonNull(exercice, "exercice");
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(etat, "etat");
        portee = portee.map(Set::copyOf);
    }

    /** @throws ValidationEchouee sur {@code etat} si la saisie ne nomme aucun état */
    public static Optional<EtatBudget> etat(Optional<String> saisie) {
        return saisie.map(texte -> Arrays.stream(EtatBudget.values()).filter(etat -> etat.name().equals(texte)).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp("etat", ETAT_INVALIDE)));
    }
}
