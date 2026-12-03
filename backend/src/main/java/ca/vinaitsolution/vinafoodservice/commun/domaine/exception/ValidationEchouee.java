package ca.vinaitsolution.vinafoodservice.commun.domaine.exception;

import java.util.List;

/** Une ou plusieurs entrées invalides, toutes rapportées en une fois : 400. */
public class ValidationEchouee extends ExceptionMetier {

    public static final String CODE = "commun.validation.invalide";

    private final List<ErreurChamp> erreurs;

    public ValidationEchouee(List<ErreurChamp> erreurs) {
        super(CODE);
        if (erreurs.isEmpty()) {
            throw new IllegalArgumentException("Une validation échouée porte au moins une erreur");
        }
        this.erreurs = List.copyOf(erreurs);
    }

    public static ValidationEchouee surLeChamp(String champ, String code) {
        return new ValidationEchouee(List.of(new ErreurChamp(champ, code)));
    }

    public List<ErreurChamp> erreurs() {
        return erreurs;
    }
}
