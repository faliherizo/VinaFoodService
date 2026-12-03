package ca.vinaitsolution.vinafoodservice.commun.infrastructure.pdf;

import java.util.Arrays;
import java.util.List;
import java.util.function.ToDoubleFunction;
import java.util.stream.IntStream;

/**
 * Largeurs des colonnes d'un tableau dans la largeur disponible : chaque colonne reçoit au moins son plus long mot
 * (borné), puis l'espace restant est réparti selon le besoin de son plus long contenu (borné) ; tout tient toujours
 * dans la page (une colonne trop étroite coupe ses mots au caractère).
 */
public final class GrilleColonnes {

    static final double PLAFOND_MOT = 90;
    static final double PLAFOND_CONTENU = 220;

    private GrilleColonnes() {
    }

    public static double[] largeurs(List<String> entetes, List<List<String>> lignes, Mesures mesures,
                                    double disponible) {
        List<List<String>> colonnes = IntStream.range(0, entetes.size())
                .mapToObj(colonne -> lignes.stream().map(ligne -> ligne.get(colonne)).toList()).toList();
        double[] minimales = IntStream.range(0, entetes.size())
                .mapToDouble(colonne -> besoin(entetes.get(colonne), colonnes.get(colonne), mesures, true)).toArray();
        double[] souhaitees = IntStream.range(0, entetes.size())
                .mapToDouble(colonne -> Math.max(minimales[colonne],
                        besoin(entetes.get(colonne), colonnes.get(colonne), mesures, false))).toArray();
        return repartir(minimales, souhaitees, disponible);
    }

    static double[] repartir(double[] minimales, double[] souhaitees, double disponible) {
        double totalMinimal = Arrays.stream(minimales).sum();
        double totalSouhaite = Arrays.stream(souhaitees).sum();
        if (totalSouhaite <= disponible) {
            return Arrays.stream(souhaitees).map(largeur -> largeur * disponible / totalSouhaite).toArray();
        }
        if (totalMinimal >= disponible) {
            return Arrays.stream(minimales).map(largeur -> largeur * disponible / totalMinimal).toArray();
        }
        double reste = disponible - totalMinimal;
        double ecart = totalSouhaite - totalMinimal;
        return IntStream.range(0, minimales.length)
                .mapToDouble(i -> minimales[i] + reste * (souhaitees[i] - minimales[i]) / ecart).toArray();
    }

    private static double besoin(String entete, List<String> cellules, Mesures mesures, boolean parMot) {
        double plafond = parMot ? PLAFOND_MOT : PLAFOND_CONTENU;
        double pourEntete = mesurer(entete, mesures.entete(), parMot);
        double pourCellules = cellules.stream()
                .mapToDouble(cellule -> mesurer(cellule, mesures.cellule(), parMot)).max().orElse(0);
        return Math.min(Math.max(pourEntete, pourCellules), plafond) + 2 * mesures.marge();
    }

    private static double mesurer(String texte, ToDoubleFunction<String> mesure, boolean parMot) {
        if (!parMot) {
            return mesure.applyAsDouble(texte);
        }
        return Arrays.stream(texte.split(" ")).mapToDouble(mesure).max().orElse(0);
    }

    /** Mesure des en-têtes (gras), des cellules, et marge intérieure de chaque côté d'une cellule. */
    public record Mesures(ToDoubleFunction<String> entete, ToDoubleFunction<String> cellule, double marge) {
    }
}
