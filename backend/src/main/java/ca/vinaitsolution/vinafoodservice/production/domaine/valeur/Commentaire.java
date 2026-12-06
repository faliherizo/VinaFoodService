package ca.vinaitsolution.vinafoodservice.production.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Optional;

/** Commentaire libre d'une perte (« bac de service non servi ») : au plus 500 caractères, vide s'il n'y a que des espaces. */
public record Commentaire(String valeur) {

    static final int MAXIMUM = 500;
    static final String INVALIDE = "production.perte.commentaire-invalide";

    public Commentaire {
        valeur = valeur == null ? "" : valeur.strip();
        if (valeur.isEmpty() || valeur.length() > MAXIMUM) {
            throw ValidationEchouee.surLeChamp("commentaire", INVALIDE);
        }
    }

    /** Vide si la saisie est absente ou blanche. */
    public static Optional<Commentaire> lire(String saisie) {
        return saisie == null || saisie.isBlank() ? Optional.empty() : Optional.of(new Commentaire(saisie));
    }
}
