package ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Map;

/**
 * Libellés d'une donnée configurée, par langue (balise BCP 47). Le français canadien, langue de référence, est obligatoire ;
 * les autres langues sont celles que le tenant active.
 */
public record Libelles(Map<String, String> parLangue) {

    public static final String LANGUE_REFERENCE = "fr-CA";
    static final int LONGUEUR_MAXIMALE = 120;
    static final String REFERENCE_ABSENTE = "referentiel.libelles.francais-requis";
    static final String INVALIDE = "referentiel.libelles.invalide";

    public Libelles {
        if (parLangue == null || estVide(parLangue.get(LANGUE_REFERENCE))) {
            throw ValidationEchouee.surLeChamp("libelles", REFERENCE_ABSENTE);
        }
        if (parLangue.values().stream().anyMatch(libelle -> estVide(libelle) || libelle.length() > LONGUEUR_MAXIMALE)) {
            throw ValidationEchouee.surLeChamp("libelles", INVALIDE);
        }
        parLangue = Map.copyOf(parLangue);
    }

    private static boolean estVide(String texte) {
        return texte == null || texte.isBlank();
    }
}
