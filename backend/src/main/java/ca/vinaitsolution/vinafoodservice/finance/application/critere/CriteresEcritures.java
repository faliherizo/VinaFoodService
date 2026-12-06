package ca.vinaitsolution.vinafoodservice.finance.application.critere;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Exercice;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/** Filtre du journal ou des comptes à payer : exercice, site, nature (journal) et sites de la portée (aucun : tout le tenant). */
public record CriteresEcritures(Exercice exercice, Optional<SiteId> site, Optional<NatureEcriture> nature, Optional<Set<SiteId>> portee) {

    public static final String NATURE_INVALIDE = "finance.ecriture.nature-invalide";

    public CriteresEcritures {
        Objects.requireNonNull(exercice, "exercice");
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(nature, "nature");
        portee = portee.map(Set::copyOf);
    }

    /** @throws ValidationEchouee sur {@code nature} si la saisie ne nomme aucune nature */
    public static Optional<NatureEcriture> nature(Optional<String> saisie) {
        return saisie.map(texte -> Arrays.stream(NatureEcriture.values()).filter(nature -> nature.name().equals(texte)).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp("nature", NATURE_INVALIDE)));
    }
}
