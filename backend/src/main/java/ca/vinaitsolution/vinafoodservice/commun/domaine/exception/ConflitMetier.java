package ca.vinaitsolution.vinafoodservice.commun.domaine.exception;

/** L'opération contredit l'état actuel (unicité, version concurrente) : 409. */
public class ConflitMetier extends ExceptionMetier {

    public ConflitMetier(String code) {
        super(code);
    }
}
