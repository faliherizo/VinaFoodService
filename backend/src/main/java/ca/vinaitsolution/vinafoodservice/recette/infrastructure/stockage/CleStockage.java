package ca.vinaitsolution.vinafoodservice.recette.infrastructure.stockage;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ReferencePhoto;

/**
 * Nom d'un binaire dans le stockage, fait des seuls identifiants : {@code photos/{tenant}/{recette}/{photo}}. Aucun texte reçu de
 * l'extérieur n'y entre ; le préfixe du tenant permet de tout retirer d'un coup à sa destruction.
 */
public final class CleStockage {

    static final String RACINE = "photos";

    private CleStockage() {
    }

    public static String de(LocataireId locataire, ReferencePhoto photo) {
        return prefixe(locataire) + photo.recette().valeur() + "/" + photo.photo().valeur();
    }

    /** Préfixe commun à tous les binaires du tenant, terminé par une barre oblique. */
    public static String prefixe(LocataireId locataire) {
        return RACINE + "/" + locataire.valeur() + "/";
    }
}
