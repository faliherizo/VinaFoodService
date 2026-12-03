package ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.CodesLocataires;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.LirePolitiqueMotDePasseRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.ReglesMotDePasseVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresConnexionLocale;
import ca.vinaitsolution.vinafoodservice.identite.domaine.politique.PolitiqueMotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ParametresConnexionLocaleRepository;

import java.util.Optional;

/**
 * Politique annoncée par l'écran de définition du mot de passe. Organisation inconnue, suspendue ou sans connexion locale : la
 * politique par défaut, sans distinction (anti-énumération).
 */
public class LirePolitiqueMotDePasseGestionnaire {

    private final CodesLocataires codes;
    private final ParametresConnexionLocaleRepository parametres;

    public LirePolitiqueMotDePasseGestionnaire(CodesLocataires codes, ParametresConnexionLocaleRepository parametres) {
        this.codes = codes;
        this.parametres = parametres;
    }

    /** Toujours présent. */
    public Optional<ReglesMotDePasseVue> traiter(LirePolitiqueMotDePasseRequete requete) {
        int longueurMinimale = codes.actifParCode(requete.organisation().valeur()).flatMap(parametres::charger)
                .filter(ParametresConnexionLocale::estActive).map(ParametresConnexionLocale::longueurMinimale)
                .orElse(PolitiqueMotDePasse.LONGUEUR_MINIMALE_PLANCHER);
        return Optional.of(new ReglesMotDePasseVue(longueurMinimale));
    }
}
