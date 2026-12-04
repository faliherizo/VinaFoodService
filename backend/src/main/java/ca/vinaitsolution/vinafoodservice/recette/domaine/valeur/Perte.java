package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.math.BigDecimal;

/** Perte à la préparation ou à la cuisson (EF-04), en pourcentage de 0 à 95, au plus une décimale. */
public record Perte(BigDecimal pourcentage) {

    static final String INVALIDE = "recette.perte.invalide";
    // Déclarée avant NULLE : l'initialisation statique suit l'ordre de déclaration.
    private static final Decimaux.Borne BORNE = new Decimaux.Borne(BigDecimal.ZERO, new BigDecimal("95"), 1);
    public static final Perte NULLE = new Perte(BigDecimal.ZERO);

    public Perte {
        if (!Decimaux.estAdmis(pourcentage, BORNE)) {
            throw new IllegalArgumentException("Perte hors bornes");
        }
        pourcentage = Decimaux.canonique(pourcentage);
    }

    /** @throws ValidationEchouee sur {@code champ} si la perte saisie est absente ou hors bornes */
    public static Perte lire(BigDecimal saisie, String champ) {
        if (!Decimaux.estAdmis(saisie, BORNE)) {
            throw ValidationEchouee.surLeChamp(champ, INVALIDE);
        }
        return new Perte(saisie);
    }
}
