package ca.vinaitsolution.vinafoodservice.commun.domaine.exception;

/** Ressource absente ou appartenant à un autre tenant : les deux cas répondent 404, sans distinction. */
public class RessourceIntrouvable extends ExceptionMetier {

    public RessourceIntrouvable(String code) {
        super(code);
    }
}
