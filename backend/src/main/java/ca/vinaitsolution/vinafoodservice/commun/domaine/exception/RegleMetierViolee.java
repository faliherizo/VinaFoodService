package ca.vinaitsolution.vinafoodservice.commun.domaine.exception;

/** Demande bien formée mais interdite par une règle métier : 422. */
public class RegleMetierViolee extends ExceptionMetier {

    public RegleMetierViolee(String code) {
        super(code);
    }
}
