package ca.vinaitsolution.vinafoodservice.conventions;

import java.util.List;

/** Corps d'une méthode {@code @Test} ou {@code @ParameterizedTest}, ligne par ligne (source et version masquée). */
record MethodeDeTest(String fichier, String nom, List<String> lignes, List<String> lignesMasquees) {

    MethodeDeTest {
        lignes = List.copyOf(lignes);
        lignesMasquees = List.copyOf(lignesMasquees);
    }

    String designation() {
        return fichier + "#" + nom;
    }
}
