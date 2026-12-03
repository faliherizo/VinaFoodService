package ca.vinaitsolution.vinafoodservice.audit.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.audit.domaine.exception.ContenuTropVolumineux;

import java.util.Collections;
import java.util.Objects;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Modification de configuration à journaliser (MT-05, règle 2) : acteur, domaine, objet et contenu soumis, aplati en chemins
 * (« formule.multiplicateur ») et valeurs textuelles triés par chemin, au plus {@value #CONTENU_MAXIMAL} caractères.
 */
public record Modification(String acteur, DomaineConfiguration domaine, String objet, SortedMap<String, String> contenu) {

    public static final int CONTENU_MAXIMAL = 65_536;
    public static final int OBJET_MAXIMAL = 100;
    public static final int ACTEUR_MAXIMAL = 255;

    public Modification {
        Objects.requireNonNull(domaine, "domaine");
        if (Objects.requireNonNull(acteur, "acteur").isBlank() || acteur.length() > ACTEUR_MAXIMAL) {
            throw new IllegalArgumentException("acteur invalide");
        }
        if (Objects.requireNonNull(objet, "objet").isBlank() || objet.length() > OBJET_MAXIMAL) {
            throw new IllegalArgumentException("objet invalide");
        }
        contenu = Collections.unmodifiableSortedMap(new TreeMap<>(Objects.requireNonNull(contenu, "contenu")));
        if (taille(contenu) > CONTENU_MAXIMAL) {
            throw new ContenuTropVolumineux();
        }
    }

    private static int taille(SortedMap<String, String> contenu) {
        return contenu.entrySet().stream().mapToInt(entree -> entree.getKey().length() + entree.getValue().length()).sum();
    }
}
