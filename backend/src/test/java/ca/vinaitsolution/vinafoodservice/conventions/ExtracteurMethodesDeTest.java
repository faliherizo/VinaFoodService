package ca.vinaitsolution.vinafoodservice.conventions;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Repère les méthodes annotées {@code @Test} ou {@code @ParameterizedTest} et isole leur corps. */
final class ExtracteurMethodesDeTest {

    private static final Pattern ANNOTATION = Pattern.compile("(?m)^\\s*@(Test|ParameterizedTest)\\b");
    private static final Pattern SIGNATURE = Pattern.compile("\\bvoid\\s+(\\w+)\\s*\\(");

    private ExtracteurMethodesDeTest() {
    }

    static List<MethodeDeTest> extraire(String fichier, String source) {
        String masquee = SourceMasquee.masquer(source);
        List<MethodeDeTest> methodes = new ArrayList<>();
        Matcher annotation = ANNOTATION.matcher(masquee);
        while (annotation.find()) {
            Matcher signature = SIGNATURE.matcher(masquee);
            if (signature.find(annotation.end())) {
                int debut = masquee.indexOf('{', fermeture(masquee, signature.end() - 1)) + 1;
                int fin = fermeture(masquee, debut - 1);
                methodes.add(new MethodeDeTest(fichier, signature.group(1), lignes(source, debut, fin),
                        lignes(masquee, debut, fin)));
            }
        }
        return methodes;
    }

    /** Position du délimiteur fermant qui équilibre celui situé à {@code ouverture}. */
    private static int fermeture(String texte, int ouverture) {
        char ouvrant = texte.charAt(ouverture);
        char fermant = ouvrant == '(' ? ')' : '}';
        int profondeur = 0;
        for (int i = ouverture; i < texte.length(); i++) {
            profondeur += texte.charAt(i) == ouvrant ? 1 : texte.charAt(i) == fermant ? -1 : 0;
            if (profondeur == 0) {
                return i;
            }
        }
        throw new IllegalArgumentException("Délimiteur non fermé à la position " + ouverture);
    }

    private static List<String> lignes(String texte, int debut, int fin) {
        return Arrays.asList(texte.substring(debut, fin).split("\n", -1));
    }
}
