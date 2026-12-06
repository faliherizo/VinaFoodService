package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;

import java.time.Instant;
import java.util.Objects;

/**
 * Acte daté d'une personne (créer une règle, remplacer un repas, soumettre ou décider un cycle) : qui, et quand. Valeur neutre,
 * partagée par les objets du menu qui tracent leur auteur.
 */
public record Acte(Acteur par, Instant le) {

    public Acte {
        Objects.requireNonNull(par, "par");
        Objects.requireNonNull(le, "le");
    }
}
