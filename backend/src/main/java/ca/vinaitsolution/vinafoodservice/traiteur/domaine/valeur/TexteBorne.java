package ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Objects;
import java.util.Optional;

/**
 * Texte saisi par une personne (lieu, restrictions, remarques, message du chef), sans espaces de bord, borné en longueur. Le code
 * d'erreur et le champ sont ceux de la saisie : la règle reste ici, une seule fois.
 */
public record TexteBorne(String valeur) {

    public TexteBorne {
        Objects.requireNonNull(valeur, "valeur");
        if (valeur.isBlank() || !valeur.equals(valeur.strip())) {
            throw new IllegalArgumentException("Texte vide ou non nettoyé");
        }
    }

    /** Bornes de longueur, champ et code d'erreur d'une saisie. */
    public record Regle(int minimum, int maximum, String champ, String code) {

        public Regle {
            Objects.requireNonNull(champ, "champ");
            Objects.requireNonNull(code, "code");
            if (minimum < 1 || maximum < minimum) {
                throw new IllegalArgumentException("Bornes invalides");
            }
        }
    }

    /** @throws ValidationEchouee si le texte est absent, blanc ou hors bornes */
    public static TexteBorne exiger(String saisie, Regle regle) {
        return facultatif(saisie, regle).orElseThrow(() -> ValidationEchouee.surLeChamp(regle.champ(), regle.code()));
    }

    /**
     * Vide si la saisie est absente ou blanche.
     *
     * @throws ValidationEchouee si le texte est hors bornes
     */
    public static Optional<TexteBorne> facultatif(String saisie, Regle regle) {
        String nettoye = saisie == null ? "" : saisie.strip();
        if (nettoye.isEmpty()) {
            return Optional.empty();
        }
        if (nettoye.length() < regle.minimum() || nettoye.length() > regle.maximum()) {
            throw ValidationEchouee.surLeChamp(regle.champ(), regle.code());
        }
        return Optional.of(new TexteBorne(nettoye));
    }
}
