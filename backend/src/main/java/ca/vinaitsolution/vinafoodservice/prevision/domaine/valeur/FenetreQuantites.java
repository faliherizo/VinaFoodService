package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

/** Jours d'historique observés pour la consommation par convive : 7 à 365 (VF-18). */
public record FenetreQuantites(Integer valeur) {

    static final int MINIMUM = 7;
    static final int MAXIMUM = 365;
    static final String INVALIDE = "prevision.quantites.parametres.fenetre-invalide";

    public FenetreQuantites {
        BornesEntieres.verifier(valeur, new BornesEntieres.Bornes(MINIMUM, MAXIMUM), "fenetreJours", INVALIDE);
    }
}
