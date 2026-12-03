package ca.vinaitsolution.vinafoodservice.commun.application.validator;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Collecte toutes les erreurs d'une demande avant de répondre, pour que l'utilisateur les corrige en une fois. Chaque champ
 * est construit par son objet valeur, qui reste la seule source de la règle.
 */
public final class ErreursValidation {

    private final List<ErreurChamp> erreurs = new ArrayList<>();

    public <T> Optional<T> champ(Supplier<T> construction) {
        try {
            return Optional.of(construction.get());
        } catch (ValidationEchouee exception) {
            erreurs.addAll(exception.erreurs());
            return Optional.empty();
        }
    }

    public void ajouter(String champ, String code) {
        erreurs.add(new ErreurChamp(champ, code));
    }

    /** @throws ValidationEchouee si au moins une erreur a été collectée */
    public void verifier() {
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
    }
}
