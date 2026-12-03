package ca.vinaitsolution.vinafoodservice.referentiel.domaine.politique;

import java.util.Optional;
import java.util.regex.Pattern;

/** {@code LUHN} : chiffres seulement et clé de contrôle de Luhn (ex. numéro d'assurance sociale canadien). */
public final class PolitiqueLuhn implements PolitiqueValidationIdentifiant {

    public static final String CODE = "LUHN";
    private static final Pattern CHIFFRES = Pattern.compile("\\d{2,}");
    private static final int BASE = 10;

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public boolean accepteParametre(Optional<String> parametre) {
        return parametre.isEmpty();
    }

    @Override
    public boolean estValide(String valeurNormalisee, Optional<String> parametre) {
        return CHIFFRES.matcher(valeurNormalisee).matches() && somme(valeurNormalisee) % BASE == 0;
    }

    private static int somme(String chiffres) {
        int somme = 0;
        for (int rang = 0; rang < chiffres.length(); rang++) {
            int chiffre = chiffres.charAt(chiffres.length() - 1 - rang) - '0';
            somme += rang % 2 == 1 ? doubler(chiffre) : chiffre;
        }
        return somme;
    }

    private static int doubler(int chiffre) {
        int produit = chiffre * 2;
        return produit > BASE - 1 ? produit - (BASE - 1) : produit;
    }
}
