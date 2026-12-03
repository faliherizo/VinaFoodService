package ca.vinaitsolution.vinafoodservice.conventions;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Normes §6.2 : marqueurs {@code // Arrange}, {@code // Act}, {@code // Assert} dans l'ordre (Arrange omis s'il n'y a
 * rien à préparer), une seule action, {@code // Act & Assert} réservé à une exception attendue, aucune logique.
 */
final class ControleAaa {

    static final String ARRANGE = "Arrange";
    static final String ACT = "Act";
    static final String ASSERT = "Assert";
    static final String ACT_ET_ASSERT = "Act & Assert";

    private static final Pattern MARQUEUR = Pattern.compile("^\\s*//\\s*(Arrange|Act & Assert|Act|Assert)\\s*$");
    private static final Pattern LOGIQUE = Pattern.compile("\\b(if|for|while|do|try|catch|switch)\\b");
    private static final Pattern EXCEPTION_ATTENDUE = Pattern.compile("assertThatThrownBy|assertThatExceptionOfType"
            + "|assertThatIllegal\\w*Exception|assertThatNullPointerException|assertThrows|isThrownBy");
    private static final List<List<String>> SEQUENCES_ADMISES = List.of(List.of(ACT, ASSERT),
            List.of(ARRANGE, ACT, ASSERT), List.of(ACT_ET_ASSERT), List.of(ARRANGE, ACT_ET_ASSERT));

    private ControleAaa() {
    }

    static List<String> ecarts(MethodeDeTest methode) {
        List<Section> sections = sections(methode);
        List<String> noms = sections.stream().map(Section::nom).toList();
        if (!SEQUENCES_ADMISES.contains(noms)) {
            return List.of(methode.designation() + " : marqueurs absents ou dans le désordre " + noms);
        }
        List<String> ecarts = new ArrayList<>();
        if (!estBlanc(methode.lignesMasquees().subList(0, sections.getFirst().debut()))) {
            ecarts.add(methode.designation() + " : du code précède le premier marqueur");
        }
        sections.forEach(section -> ecarts.addAll(ecartsDeSection(methode, section)));
        if (LOGIQUE.matcher(String.join("\n", methode.lignesMasquees())).find()) {
            ecarts.add(methode.designation() + " : logique (if, boucle, try, switch) dans le test");
        }
        return ecarts;
    }

    private static List<String> ecartsDeSection(MethodeDeTest methode, Section section) {
        String code = String.join("\n", methode.lignesMasquees().subList(section.debut() + 1, section.fin()));
        if (code.isBlank()) {
            return List.of(methode.designation() + " : section « " + section.nom() + " » vide");
        }
        List<String> ecarts = new ArrayList<>();
        boolean estAction = section.nom().startsWith(ACT);
        int instructions = instructions(code);
        if (estAction && instructions != 1) {
            ecarts.add(methode.designation() + " : « " + section.nom() + " » contient " + instructions
                    + " instructions (une seule action attendue)");
        }
        if (section.nom().equals(ACT_ET_ASSERT) && !EXCEPTION_ATTENDUE.matcher(code).find()) {
            ecarts.add(methode.designation() + " : « Act & Assert » réservé à une exception attendue");
        }
        return ecarts;
    }

    private static List<Section> sections(MethodeDeTest methode) {
        List<Section> sections = new ArrayList<>();
        List<String> lignes = methode.lignes();
        for (int i = 0; i < lignes.size(); i++) {
            Matcher marqueur = MARQUEUR.matcher(lignes.get(i));
            if (marqueur.matches()) {
                sections.add(new Section(marqueur.group(1), i, lignes.size()));
            }
        }
        for (int i = 0; i < sections.size() - 1; i++) {
            sections.set(i, sections.get(i).termineeA(sections.get(i + 1).debut()));
        }
        return sections;
    }

    /** Points-virgules hors de toute parenthèse, accolade ou crochet : une instruction de premier niveau chacun. */
    static int instructions(String code) {
        int profondeur = 0;
        int instructions = 0;
        for (char caractere : code.toCharArray()) {
            profondeur += "({[".indexOf(caractere) >= 0 ? 1 : ")}]".indexOf(caractere) >= 0 ? -1 : 0;
            instructions += caractere == ';' && profondeur == 0 ? 1 : 0;
        }
        return instructions;
    }

    private static boolean estBlanc(List<String> lignes) {
        return lignes.stream().allMatch(String::isBlank);
    }

    private record Section(String nom, int debut, int fin) {

        Section termineeA(int nouvelleFin) {
            return new Section(nom, debut, nouvelleFin);
        }
    }
}
