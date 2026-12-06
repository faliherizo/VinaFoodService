package ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Étape du journal d'une demande, en ajout seul : l'état atteint, qui l'a fait passer (sujet, jamais un nom), quand, et le message
 * du chef au résident s'il y en a un.
 */
public record Etape(EtatDemandeTraiteur etat, Acteur par, Instant le, Optional<TexteBorne> message) {

    public Etape {
        Objects.requireNonNull(etat, "etat");
        Objects.requireNonNull(par, "par");
        Objects.requireNonNull(le, "le");
        Objects.requireNonNull(message, "message");
    }
}
