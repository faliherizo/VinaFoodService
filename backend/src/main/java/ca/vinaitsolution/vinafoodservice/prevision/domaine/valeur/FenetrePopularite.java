package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

/** Jours d'historique observés par la popularité : 28 à 730, deux saisons d'une même époque au plus (VF-17). */
public record FenetrePopularite(Integer valeur) {

    static final int MINIMUM = 28;
    static final int MAXIMUM = 730;
    static final String INVALIDE = "prevision.popularite.parametres.fenetre-invalide";

    public FenetrePopularite {
        BornesEntieres.verifier(valeur, new BornesEntieres.Bornes(MINIMUM, MAXIMUM), "fenetreJours", INVALIDE);
    }
}
