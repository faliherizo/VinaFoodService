package ca.vinaitsolution.vinafoodservice.conventions;

/**
 * Source Java dont les littéraux (chaînes, blocs de texte, caractères) et les commentaires sont remplacés par des
 * espaces, sauts de ligne conservés : les accolades, points-virgules et mots-clés qui restent sont ceux du code.
 */
final class SourceMasquee {

    private final String original;
    private final StringBuilder masque;
    private int position;

    private SourceMasquee(String original) {
        this.original = original;
        this.masque = new StringBuilder(original.length());
    }

    static String masquer(String source) {
        SourceMasquee analyse = new SourceMasquee(source);
        analyse.parcourir();
        return analyse.masque.toString();
    }

    private void parcourir() {
        while (position < original.length()) {
            if (commencePar("\"\"\"")) {
                blanchirJusqua("\"\"\"", 3);
            } else if (commencePar("//")) {
                blanchirJusqua("\n", 2);
            } else if (commencePar("/*")) {
                blanchirJusqua("*/", 2);
            } else if (commencePar("\"") || commencePar("'")) {
                blanchirLitteral(original.charAt(position));
            } else {
                masque.append(original.charAt(position++));
            }
        }
    }

    private boolean commencePar(String motif) {
        return original.startsWith(motif, position);
    }

    private void blanchirJusqua(String fin, int longueurDebut) {
        int finTrouvee = original.indexOf(fin, position + longueurDebut);
        int limite = finTrouvee < 0 ? original.length() : finTrouvee + (fin.equals("\n") ? 0 : fin.length());
        blanchir(limite);
    }

    private void blanchirLitteral(char delimiteur) {
        int curseur = position + 1;
        while (curseur < original.length() && original.charAt(curseur) != delimiteur) {
            curseur += original.charAt(curseur) == '\\' ? 2 : 1;
        }
        blanchir(Math.min(curseur + 1, original.length()));
    }

    private void blanchir(int limite) {
        for (; position < limite; position++) {
            masque.append(original.charAt(position) == '\n' ? '\n' : ' ');
        }
    }
}
