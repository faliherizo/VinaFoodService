package ca.vinaitsolution.vinafoodservice.identite.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Connexion par compte local d'un tenant (EF-30, ADR 0039) : une donnée, jamais une condition du code. Absente, la connexion locale
 * est refusée (refus par défaut) ; essais permis avant verrouillage, durée du verrouillage, validité du lien de réinitialisation et
 * longueur minimale du mot de passe sont réglés par l'administrateur des accès.
 */
public record ParametresConnexionLocale(LocataireId locataire, boolean estActive, int essaisMaximum, int verrouillageMinutes,
                                        int validiteLienMinutes, int longueurMinimale) {

    static final int ESSAIS_DEFAUT = 5;
    static final int VERROUILLAGE_DEFAUT = 15;
    static final int VALIDITE_LIEN_DEFAUT = 15;
    /** Plancher de l'appel d'offres (DV-4.6), le même que celui de la politique de mot de passe. */
    public static final int LONGUEUR_PLANCHER = 8;
    private static final Borne ESSAIS = new Borne("essaisMaximum", 3, 10);
    private static final Borne VERROUILLAGE = new Borne("verrouillageMinutes", 1, 1440);
    private static final Borne VALIDITE_LIEN = new Borne("validiteLienMinutes", 5, 60);
    private static final Borne LONGUEUR = new Borne("longueurMinimale", LONGUEUR_PLANCHER, 64);

    private record Borne(String champ, int minimum, int maximum) {

        void controler(int valeur, List<ErreurChamp> erreurs) {
            if (valeur < minimum || valeur > maximum) {
                erreurs.add(new ErreurChamp(champ, "identite.connexion-locale." + champ + "-invalide"));
            }
        }
    }

    public ParametresConnexionLocale {
        Objects.requireNonNull(locataire, "locataire");
        List<ErreurChamp> erreurs = new ArrayList<>();
        ESSAIS.controler(essaisMaximum, erreurs);
        VERROUILLAGE.controler(verrouillageMinutes, erreurs);
        VALIDITE_LIEN.controler(validiteLienMinutes, erreurs);
        LONGUEUR.controler(longueurMinimale, erreurs);
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
    }

    /** Tenant qui n'a rien réglé : connexion locale inactive, valeurs conseillées (OWASP, 10_securite §1). */
    public static ParametresConnexionLocale parDefaut(LocataireId locataire) {
        return new ParametresConnexionLocale(locataire, false, ESSAIS_DEFAUT, VERROUILLAGE_DEFAUT, VALIDITE_LIEN_DEFAUT,
                LONGUEUR_PLANCHER);
    }

    public Duration verrouillage() {
        return Duration.ofMinutes(verrouillageMinutes);
    }

    public Duration validiteLien() {
        return Duration.ofMinutes(validiteLienMinutes);
    }
}
