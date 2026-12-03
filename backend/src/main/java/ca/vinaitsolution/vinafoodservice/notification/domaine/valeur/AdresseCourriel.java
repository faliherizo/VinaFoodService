package ca.vinaitsolution.vinafoodservice.notification.domaine.valeur;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Adresse courriel d'un destinataire (MT-08 a, règle 1) : forme simple contrôlée, au plus {@value #LONGUEUR_MAXIMALE} caractères,
 * aucun espace ni saut de ligne (pas d'injection d'en-tête).
 */
public record AdresseCourriel(String valeur) {

    public static final int LONGUEUR_MAXIMALE = 254;
    private static final Pattern FORME = Pattern.compile("[^\\s@<>,;:\"()\\[\\]]{1,64}@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}");

    public AdresseCourriel {
        Objects.requireNonNull(valeur, "valeur");
        if (!estValide(valeur)) {
            throw new IllegalArgumentException("adresse courriel invalide");
        }
    }

    public static boolean estValide(String texte) {
        return texte.length() <= LONGUEUR_MAXIMALE && FORME.matcher(texte).matches();
    }
}
