package ca.vinaitsolution.vinafoodservice.commun.infrastructure.codebarre;

import java.util.ArrayList;
import java.util.List;

/**
 * Code 128, jeu B (ISO/IEC 15417) : codes à barres « normalisés » des notes évolutives (DV-2.15, ADR 0054). Rend les largeurs, en
 * modules, des barres et des espaces alternés (barre d'abord) : départ B, un symbole par caractère, clé de contrôle (modulo 103),
 * arrêt. Le jeu B couvre l'ASCII imprimable (32 à 126) ; tout autre caractère est refusé.
 */
public final class Code128 {

    public static final int DEPART_B = 104;
    public static final int ARRET = 106;
    public static final int MODULO = 103;
    public static final int LONGUEUR_MAXIMALE = 80;

    /** Motifs des 107 symboles (valeurs 0 à 106), largeurs de barres et d'espaces en modules ; l'arrêt en compte sept. */
    static final List<String> MOTIFS = List.of(
            "212222", "222122", "222221", "121223", "121322", "131222", "122213", "122312", "132212", "221213",
            "221312", "231212", "112232", "122132", "122231", "113222", "123122", "123221", "223211", "221132",
            "221231", "213212", "223112", "312131", "311222", "321122", "321221", "312212", "322112", "322211",
            "212123", "212321", "232121", "111323", "131123", "131321", "112313", "132113", "132311", "211313",
            "231113", "231311", "112133", "112331", "132131", "113123", "113321", "133121", "313121", "211331",
            "231131", "213113", "213311", "213131", "311123", "311321", "331121", "312113", "312311", "332111",
            "314111", "221411", "431111", "111224", "111422", "121124", "121421", "141122", "141221", "112214",
            "112412", "122114", "122411", "142112", "142211", "241211", "221114", "413111", "241112", "134111",
            "111242", "121142", "121241", "114212", "124112", "124211", "411212", "421112", "421211", "212141",
            "214121", "412121", "111143", "111341", "131141", "114113", "114311", "411113", "411311", "113141",
            "114131", "311141", "411131", "211412", "211214", "211232", "2331112");

    private Code128() {
    }

    /** Valeurs des symboles : départ B, caractères, clé de contrôle, arrêt. */
    public static List<Integer> symboles(String texte) {
        if (texte == null || texte.isEmpty() || texte.length() > LONGUEUR_MAXIMALE
                || texte.chars().anyMatch(caractere -> caractere < ' ' || caractere > '~')) {
            throw new IllegalArgumentException("Texte hors du jeu B du Code 128 (ASCII imprimable, 1 à 80 caractères)");
        }
        List<Integer> symboles = new ArrayList<>();
        symboles.add(DEPART_B);
        int somme = DEPART_B;
        for (int rang = 0; rang < texte.length(); rang++) {
            int valeur = texte.charAt(rang) - ' ';
            symboles.add(valeur);
            somme += valeur * (rang + 1);
        }
        symboles.add(somme % MODULO);
        symboles.add(ARRET);
        return List.copyOf(symboles);
    }

    /** Largeurs en modules, barre et espace alternés, barre d'abord ; la dernière largeur est la barre finale de l'arrêt. */
    public static List<Integer> largeurs(String texte) {
        return symboles(texte).stream().flatMap(symbole -> MOTIFS.get(symbole).chars().mapToObj(chiffre -> chiffre - '0')).toList();
    }
}
