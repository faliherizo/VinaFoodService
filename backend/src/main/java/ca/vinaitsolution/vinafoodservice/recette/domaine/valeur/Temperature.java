package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.math.BigDecimal;

/** Température en degrés Celsius, de −50 à 350, au plus une décimale (cuisson, maintien de la qualité). */
public record Temperature(BigDecimal degres) {

    static final String INVALIDE = "recette.temperature.invalide";
    private static final Decimaux.Borne BORNE = new Decimaux.Borne(new BigDecimal("-50"), new BigDecimal("350"), 1);

    public Temperature {
        if (!Decimaux.estAdmis(degres, BORNE)) {
            throw new IllegalArgumentException("Température hors bornes");
        }
        degres = Decimaux.canonique(degres);
    }

    /** @throws ValidationEchouee sur {@code champ} si la température saisie est hors bornes */
    public static Temperature lire(BigDecimal saisie, String champ) {
        if (!Decimaux.estAdmis(saisie, BORNE)) {
            throw ValidationEchouee.surLeChamp(champ, INVALIDE);
        }
        return new Temperature(saisie);
    }
}
