package ca.vinaitsolution.vinafoodservice.portabilite.infrastructure.archive;

import java.util.List;
import java.util.stream.Collectors;

/** Ligne CSV RFC 4180 : un champ contenant séparateur, guillemet ou saut de ligne est cité, ses guillemets doublés ; null = vide. */
public final class Csv {

    private Csv() {
    }

    public static String ligne(List<String> champs) {
        return champs.stream().map(Csv::champ).collect(Collectors.joining(",")) + "\r\n";
    }

    static String champ(String valeur) {
        if (valeur == null) {
            return "";
        }
        boolean doitCiter = valeur.chars().anyMatch(caractere -> caractere == ',' || caractere == '"' || caractere == '\n'
                || caractere == '\r');
        return doitCiter ? '"' + valeur.replace("\"", "\"\"") + '"' : valeur;
    }
}
