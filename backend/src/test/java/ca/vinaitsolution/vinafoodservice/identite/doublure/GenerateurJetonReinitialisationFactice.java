package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.identite.application.port.GenerateurJetonReinitialisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.JetonReinitialisation;

/** Doublure du générateur : jetons numérotés (prévisibles pour l'essai), empreinte stable qui ne contient pas le jeton. */
public final class GenerateurJetonReinitialisationFactice implements GenerateurJetonReinitialisation {

    private int emis;

    /** Jeton de rang donné, tel que {@link #nouveau()} le produit. */
    public static String jetonNumero(int rang) {
        return String.format("%043d", rang);
    }

    @Override
    public JetonReinitialisation nouveau() {
        emis++;
        return new JetonReinitialisation(jetonNumero(emis));
    }

    @Override
    public String empreinte(JetonReinitialisation jeton) {
        return new StringBuilder(jeton.reveler()).reverse().toString().replace('0', 'z');
    }
}
