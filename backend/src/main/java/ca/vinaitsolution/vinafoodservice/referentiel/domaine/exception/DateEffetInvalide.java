package ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** La date de fin précède le début d'effet. */
public class DateEffetInvalide extends RegleMetierViolee {

    public static final String CODE = "referentiel.date-effet-invalide";

    public DateEffetInvalide() {
        super(CODE);
    }
}
