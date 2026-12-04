package ca.vinaitsolution.vinafoodservice.recette.application.critere;

import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.EtatRecette;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Filtres du bottin : texte du nom, type de plat, état, et denrées exclues (celles qui portent l'allergène exclu : une recette
 * dont la version affichée en emploie une est écartée).
 */
public record CriteresRecettes(Optional<String> recherche, Optional<UUID> typePlat, Optional<EtatRecette> etat,
                               Optional<Set<UUID>> denreesExclues) {

    public static final CriteresRecettes AUCUN = new CriteresRecettes(Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty());

    public CriteresRecettes {
        Objects.requireNonNull(recherche, "recherche");
        Objects.requireNonNull(typePlat, "typePlat");
        Objects.requireNonNull(etat, "etat");
        denreesExclues = denreesExclues.map(Set::copyOf);
    }
}
