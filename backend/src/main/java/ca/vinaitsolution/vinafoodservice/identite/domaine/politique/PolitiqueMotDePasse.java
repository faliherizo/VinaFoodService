package ca.vinaitsolution.vinafoodservice.identite.domaine.politique;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresConnexionLocale;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.RegleMotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntPredicate;

/**
 * Politique de mot de passe (DV-4.6, EF-32) : au moins {@code longueurMinimale} caractères (8 au plus bas, réglée par le tenant), une
 * majuscule, une minuscule, un chiffre, un caractère spécial, au plus {@value #LONGUEUR_MAXIMALE} caractères (borne le coût du
 * hachage) et pas l'identifiant de la personne. Un refus nomme <b>chaque</b> règle non respectée.
 */
public record PolitiqueMotDePasse(int longueurMinimale) {

    public static final int LONGUEUR_MINIMALE_PLANCHER = ParametresConnexionLocale.LONGUEUR_PLANCHER;
    public static final int LONGUEUR_MAXIMALE = 128;
    /** Un identifiant plus court se retrouverait par hasard dans tout mot de passe : la règle ne s'applique qu'à partir de là. */
    static final int IDENTIFIANT_SIGNIFICATIF = 3;

    public PolitiqueMotDePasse {
        if (longueurMinimale < LONGUEUR_MINIMALE_PLANCHER || longueurMinimale > LONGUEUR_MAXIMALE) {
            throw new IllegalArgumentException("longueur minimale hors bornes");
        }
    }

    /** Politique d'un tenant qui n'a rien réglé : le plancher de l'appel d'offres. */
    public static PolitiqueMotDePasse parDefaut() {
        return new PolitiqueMotDePasse(LONGUEUR_MINIMALE_PLANCHER);
    }

    /** Règles que ce mot de passe ne respecte pas, dans l'ordre de leur annonce à l'écran ; vide s'il est conforme. */
    public List<RegleMotDePasse> reglesNonRespectees(MotDePasse motDePasse, SujetUtilisateur identifiant) {
        String texte = motDePasse.reveler();
        List<RegleMotDePasse> regles = new ArrayList<>();
        ajouterSi(regles, texte.codePointCount(0, texte.length()) < longueurMinimale, RegleMotDePasse.LONGUEUR_MINIMALE);
        ajouterSi(regles, texte.codePointCount(0, texte.length()) > LONGUEUR_MAXIMALE, RegleMotDePasse.LONGUEUR_MAXIMALE);
        ajouterSi(regles, aucun(texte, Character::isUpperCase), RegleMotDePasse.MAJUSCULE);
        ajouterSi(regles, aucun(texte, Character::isLowerCase), RegleMotDePasse.MINUSCULE);
        ajouterSi(regles, aucun(texte, Character::isDigit), RegleMotDePasse.CHIFFRE);
        ajouterSi(regles, aucun(texte, caractere -> !Character.isLetterOrDigit(caractere)), RegleMotDePasse.CARACTERE_SPECIAL);
        ajouterSi(regles, contientIdentifiant(texte, identifiant), RegleMotDePasse.IDENTIFIANT);
        return List.copyOf(regles);
    }

    /** @throws ValidationEchouee sur le champ {@code motDePasse}, une erreur par règle non respectée */
    public void verifier(MotDePasse motDePasse, SujetUtilisateur identifiant) {
        List<RegleMotDePasse> regles = reglesNonRespectees(motDePasse, identifiant);
        if (!regles.isEmpty()) {
            throw new ValidationEchouee(regles.stream().map(regle -> new ErreurChamp(MotDePasse.CHAMP, regle.code())).toList());
        }
    }

    private static void ajouterSi(List<RegleMotDePasse> regles, boolean nonRespectee, RegleMotDePasse regle) {
        if (nonRespectee) {
            regles.add(regle);
        }
    }

    private static boolean aucun(String texte, IntPredicate critere) {
        return texte.codePoints().noneMatch(critere);
    }

    private static boolean contientIdentifiant(String texte, SujetUtilisateur identifiant) {
        String sujet = identifiant.valeur().toLowerCase(Locale.ROOT);
        return sujet.length() >= IDENTIFIANT_SIGNIFICATIF && texte.toLowerCase(Locale.ROOT).contains(sujet);
    }
}
