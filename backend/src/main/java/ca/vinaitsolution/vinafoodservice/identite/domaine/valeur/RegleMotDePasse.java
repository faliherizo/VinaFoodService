package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

/** Règles de la politique de mot de passe (DV-4.6, EF-32) : chacune a un code stable que l'interface traduit et nomme. */
public enum RegleMotDePasse {
    LONGUEUR_MINIMALE("longueur-minimale"),
    LONGUEUR_MAXIMALE("longueur-maximale"),
    MAJUSCULE("majuscule"),
    MINUSCULE("minuscule"),
    CHIFFRE("chiffre"),
    CARACTERE_SPECIAL("caractere-special"),
    IDENTIFIANT("identifiant");

    private static final String PREFIXE = "identite.mot-de-passe.";

    private final String suffixe;

    RegleMotDePasse(String suffixe) {
        this.suffixe = suffixe;
    }

    /** Code stable de la règle non respectée, p. ex. {@code identite.mot-de-passe.majuscule}. */
    public String code() {
        return PREFIXE + suffixe;
    }
}
