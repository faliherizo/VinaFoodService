package ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/** Code d'un module fonctionnel (celui de son paquet, ADR 0019) : minuscules seulement. */
public record CodeModule(String valeur) implements Comparable<CodeModule> {

    static final String INCONNU = "locataire.module-inconnu";
    private static final Pattern FORME = Pattern.compile("[a-z]{2,40}");

    public CodeModule {
        if (!estBienForme(valeur)) {
            throw ValidationEchouee.surLeChamp("inactifs", INCONNU);
        }
    }

    /** Code lu dans le champ désigné de la demande (composition d'une offre, MT-10 b) : un code mal formé y est rapporté. */
    public static CodeModule duChamp(String valeur, String champ) {
        if (!estBienForme(valeur)) {
            throw ValidationEchouee.surLeChamp(champ, INCONNU);
        }
        return new CodeModule(valeur);
    }

    private static boolean estBienForme(String valeur) {
        return valeur != null && FORME.matcher(valeur).matches();
    }

    @Override
    public int compareTo(CodeModule autre) {
        return valeur.compareTo(autre.valeur);
    }
}
