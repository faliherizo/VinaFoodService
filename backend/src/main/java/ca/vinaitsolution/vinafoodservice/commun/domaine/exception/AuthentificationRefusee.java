package ca.vinaitsolution.vinafoodservice.commun.domaine.exception;

/** Identité non établie par la demande (identifiants refusés) : 401, une seule réponse quel que soit le motif. */
public class AuthentificationRefusee extends ExceptionMetier {

    public AuthentificationRefusee(String code) {
        super(code);
    }
}
