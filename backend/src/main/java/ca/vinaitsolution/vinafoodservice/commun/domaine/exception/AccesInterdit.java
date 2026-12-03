package ca.vinaitsolution.vinafoodservice.commun.domaine.exception;

/** Identité établie, mais l'opération lui est interdite tant qu'une condition n'est pas remplie : 403. */
public class AccesInterdit extends ExceptionMetier {

    public AccesInterdit(String code) {
        super(code);
    }
}
