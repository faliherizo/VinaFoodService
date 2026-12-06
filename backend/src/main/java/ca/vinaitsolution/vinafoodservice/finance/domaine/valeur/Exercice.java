package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.time.LocalDate;

/** Exercice budgétaire du 1er janvier au 31 décembre (EF-51, EF-52) ; de 2000 à 2100. */
public record Exercice(int annee) {

    public static final String INVALIDE = "finance.budget.exercice-invalide";
    private static final int ANNEE_MIN = 2000;
    private static final int ANNEE_MAX = 2100;

    public Exercice {
        if (annee < ANNEE_MIN || annee > ANNEE_MAX) {
            throw ValidationEchouee.surLeChamp("exercice", INVALIDE);
        }
    }

    public static Exercice de(LocalDate jour) {
        return new Exercice(jour.getYear());
    }

    public LocalDate du() {
        return LocalDate.of(annee, 1, 1);
    }

    public LocalDate au() {
        return LocalDate.of(annee, 12, 31);
    }

    /** Ce jour ramené dans l'exercice : le 1er janvier s'il le précède, le 31 décembre s'il le suit. */
    public LocalDate borner(LocalDate jour) {
        if (jour.isBefore(du())) {
            return du();
        }
        return jour.isAfter(au()) ? au() : jour;
    }

    public boolean contient(LocalDate jour) {
        return jour.getYear() == annee;
    }
}
