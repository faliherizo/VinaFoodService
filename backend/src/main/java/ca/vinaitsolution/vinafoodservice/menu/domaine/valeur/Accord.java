package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Objects;

/** Accord proscrit (EF-21) : un mets de la première famille et un autre de la seconde ne s'offrent pas au même repas. */
public record Accord(FamilleId premiere, FamilleId seconde) {

    static final String INVALIDE = "menu.regle.accord-invalide";

    public Accord {
        Objects.requireNonNull(premiere, "premiere");
        Objects.requireNonNull(seconde, "seconde");
        if (premiere.equals(seconde)) {
            throw ValidationEchouee.surLeChamp(Parametre.ACCORDS.champ(), INVALIDE);
        }
    }
}
