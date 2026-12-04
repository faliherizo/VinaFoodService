package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.util.Objects;
import java.util.OptionalInt;

/**
 * Calage d'un cycle sur les cédules d'un site (EF-17) : le séjour le plus long des cédules en vigueur et la durée proposée qui
 * le couvre ; vides sans cédule.
 */
public record Calage(OptionalInt sejourLePlusLong, OptionalInt dureeProposee) {

    public Calage {
        Objects.requireNonNull(sejourLePlusLong, "sejourLePlusLong");
        Objects.requireNonNull(dureeProposee, "dureeProposee");
    }

    public static Calage sansCedule() {
        return new Calage(OptionalInt.empty(), OptionalInt.empty());
    }
}
