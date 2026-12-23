package ca.vinaitsolution.vinafoodservice.finance.application.critere;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.PartBudget;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Exercice;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Filtre du journal ou des comptes à payer : exercice, site, nature (journal), sites de la portée (aucun : tout le tenant) et part du
 * budget de la personne (ADR 0195 : tout le site, les seules dates couvertes par la période d'un des budgets de son prestataire du
 * même site, ou rien).
 */
public record CriteresEcritures(Exercice exercice, Optional<SiteId> site, Optional<NatureEcriture> nature, Optional<Set<SiteId>> portee,
                                PartBudget part) {

    public static final String NATURE_INVALIDE = "finance.ecriture.nature-invalide";

    public CriteresEcritures {
        Objects.requireNonNull(exercice, "exercice");
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(nature, "nature");
        portee = portee.map(Set::copyOf);
        Objects.requireNonNull(part, "part");
    }

    /** @throws ValidationEchouee sur {@code nature} si la saisie ne nomme aucune nature */
    public static Optional<NatureEcriture> nature(Optional<String> saisie) {
        return saisie.map(texte -> Arrays.stream(NatureEcriture.values()).filter(nature -> nature.name().equals(texte)).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp("nature", NATURE_INVALIDE)));
    }
}
