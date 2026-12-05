package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

/** Paramètre qu'une stratégie de composition lit dans une règle ; son champ nomme l'erreur de saisie. */
public enum Parametre {
    FAMILLES("parametres.familles"),
    ACCORDS("parametres.accords"),
    SEUIL("parametres.seuil"),
    TYPES_REPAS("parametres.typesRepas"),
    TYPES_PLAT("parametres.typesPlat");

    private final String champ;

    Parametre(String champ) {
        this.champ = champ;
    }

    public String champ() {
        return champ;
    }
}
