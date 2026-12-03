package ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Version d'un formulaire (MT-06 b, règle 2) : numéro, 1 à {@value #CHAMPS_MAXIMUM} champs de codes distincts, rédaction et, une fois
 * publiée, publication par une autre personne.
 */
public record VersionFormulaire(int numero, List<ChampFormulaire> champs, Signature redaction, Optional<Signature> publication) {

    public static final int CHAMPS_MAXIMUM = 30;

    public VersionFormulaire {
        champs = List.copyOf(champs);
        Objects.requireNonNull(redaction, "redaction");
        Objects.requireNonNull(publication, "publication");
        if (numero < 1 || !sontValides(champs)) {
            throw new IllegalArgumentException("version invalide");
        }
    }

    public static boolean sontValides(List<ChampFormulaire> champs) {
        return !champs.isEmpty() && champs.size() <= CHAMPS_MAXIMUM
                && new HashSet<>(champs.stream().map(ChampFormulaire::code).toList()).size() == champs.size();
    }

    public boolean estPubliee() {
        return publication.isPresent();
    }
}
