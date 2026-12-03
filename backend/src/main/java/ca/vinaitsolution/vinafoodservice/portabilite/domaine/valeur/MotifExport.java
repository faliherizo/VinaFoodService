package ca.vinaitsolution.vinafoodservice.portabilite.domaine.valeur;

import java.util.Objects;

/** Motif d'un export complet (MT-09 a, règle 4) : de {@value #MINIMUM} à {@value #MAXIMUM} caractères, sans caractère de contrôle. */
public record MotifExport(String valeur) {

    public static final int MINIMUM = 5;
    public static final int MAXIMUM = 500;

    public MotifExport {
        Objects.requireNonNull(valeur, "valeur");
        valeur = valeur.strip();
        if (!estValide(valeur)) {
            throw new IllegalArgumentException("motif invalide");
        }
    }

    public static boolean estValide(String texte) {
        String motif = texte.strip();
        return motif.length() >= MINIMUM && motif.length() <= MAXIMUM && motif.chars().noneMatch(Character::isISOControl);
    }
}
