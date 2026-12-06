package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

/** Erreur d'une ligne de reprise : la colonne fautive (nom fr-CA ; vide pour la ligne entière) et un code stable, jamais la valeur. */
public record ErreurRepriseVue(Optional<String> colonne, String code) {

    public ErreurRepriseVue {
        Objects.requireNonNull(colonne, "colonne");
        Objects.requireNonNull(code, "code");
    }

    public static ErreurRepriseVue surLaColonne(String colonne, String code) {
        return new ErreurRepriseVue(Optional.of(colonne), code);
    }

    public static ErreurRepriseVue surLaLigne(String code) {
        return new ErreurRepriseVue(Optional.empty(), code);
    }

    /**
     * Construit une valeur par son objet valeur, seule source de la règle ; un refus ajoute ses codes à {@code erreurs}, sur la
     * colonne {@code colonne}, et rend vide.
     */
    public static <T> Optional<T> lire(List<ErreurRepriseVue> erreurs, String colonne, Supplier<T> construction) {
        try {
            return Optional.of(construction.get());
        } catch (ValidationEchouee refus) {
            refus.erreurs().forEach(erreur -> erreurs.add(surLaColonne(colonne, erreur.code())));
            return Optional.empty();
        }
    }
}
