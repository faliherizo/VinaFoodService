package ca.vinaitsolution.vinafoodservice.cout.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CompositionsCout;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Coût d'une version de recette, variante comprise (VF-88, EF-02, EF-08), à un site et à une date des prix (le jour de l'horloge si
 * absente), et de son lot de portions à produire (les portions de base si absentes ; de 1 à {@value #PORTIONS_MAX}, comme la mise à
 * l'échelle du bottin).
 */
public record CoutVarianteRequete(LocataireId locataire, SiteId site, Optional<LocalDate> jour, CompositionsCout.Variante variante,
                                  Optional<Integer> portions) {

    public static final int PORTIONS_MAX = 100_000;
    public static final String PORTIONS_INVALIDES = "cout.portions.invalides";

    /** @throws ValidationEchouee sur {@code portions} hors de 1 à {@value #PORTIONS_MAX} */
    public CoutVarianteRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(jour, "jour");
        Objects.requireNonNull(variante, "variante");
        Objects.requireNonNull(portions, "portions");
        if (portions.filter(demandees -> demandees < 1 || demandees > PORTIONS_MAX).isPresent()) {
            throw ValidationEchouee.surLeChamp("portions", PORTIONS_INVALIDES);
        }
    }
}
