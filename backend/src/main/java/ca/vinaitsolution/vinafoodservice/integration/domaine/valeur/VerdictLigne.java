package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import java.util.List;
import java.util.Objects;

/**
 * Verdict d'une ligne du fichier (en-tête = ligne 1) : statut, clé naturelle lue (code de denrée, nom de recette… ; tronquée à
 * {@value #CLE_MAX} caractères, vide si illisible) et erreurs, présentes si et seulement si la ligne est rejetée.
 */
public record VerdictLigne(int numero, StatutLigneReprise statut, String cle, List<ErreurLecture> erreurs) {

    public static final int CLE_MAX = 80;

    public VerdictLigne {
        Objects.requireNonNull(statut, "statut");
        Objects.requireNonNull(cle, "cle");
        erreurs = List.copyOf(erreurs);
        if (numero < 2) {
            throw new IllegalArgumentException("Une ligne de données suit l'en-tête");
        }
        if ((statut == StatutLigneReprise.REJETEE) == erreurs.isEmpty()) {
            throw new IllegalArgumentException("Une ligne rejetée, et elle seule, porte ses erreurs");
        }
        cle = cle.length() > CLE_MAX ? cle.substring(0, CLE_MAX) : cle;
    }
}
