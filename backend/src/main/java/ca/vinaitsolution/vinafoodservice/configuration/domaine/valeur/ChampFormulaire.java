package ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur;

import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Champ d'un formulaire (MT-06 b, règle 1) : code, libellés, type du code, caractère obligatoire, contraintes cohérentes avec le
 * type (longueur de 1 à {@value #LONGUEUR_MAXIMALE} pour un texte, bornes ordonnées pour un nombre, catalogue pour une liste).
 */
public record ChampFormulaire(String code, Map<String, String> libelles, TypeChamp type, boolean estObligatoire, ContraintesChamp contraintes) {

    public static final int LONGUEUR_MAXIMALE = 2000;
    private static final Pattern CODE = Pattern.compile("[a-z0-9-]{1,40}");

    public ChampFormulaire {
        Objects.requireNonNull(code, "code");
        libelles = Map.copyOf(libelles);
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(contraintes, "contraintes");
        if (!CODE.matcher(code).matches() || !estCoherent(type, contraintes)) {
            throw new IllegalArgumentException("champ invalide");
        }
    }

    public static boolean estCodeValide(String code) {
        return CODE.matcher(code).matches();
    }

    /** Contraintes admises par le type : aucune contrainte étrangère au type, et celles du type bien formées. */
    public static boolean estCoherent(TypeChamp type, ContraintesChamp contraintes) {
        boolean longueur = contraintes.longueurMaximale().map(valeur -> type == TypeChamp.TEXTE && valeur >= 1 && valeur <= LONGUEUR_MAXIMALE)
                .orElse(true);
        boolean bornes = (contraintes.minimum().isEmpty() && contraintes.maximum().isEmpty() || type == TypeChamp.NOMBRE)
                && !(contraintes.minimum().isPresent() && contraintes.maximum().isPresent()
                && contraintes.minimum().get().compareTo(contraintes.maximum().get()) > 0);
        boolean catalogue = contraintes.catalogue().isPresent() == (type == TypeChamp.LISTE);
        return longueur && bornes && catalogue;
    }
}
