package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.SessionsLocales;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Doublure des sessions locales en vigueur (suite de contrat) : génération, utilisateur actif, mode local actif. */
public final class SessionsLocalesFixes implements SessionsLocales {

    private record Etat(int generation, boolean estUtilisateurActif, boolean estModeActif) {
    }

    private final Map<List<Object>, Etat> comptes = new HashMap<>();

    public void preparer(LocataireId locataire, SessionsLocalesContrat.Compte compte) {
        comptes.put(List.of(locataire, compte.sujet(), compte.methode()), new Etat(compte.generation(),
                compte.etats().estUtilisateurActif(), compte.etats().estModeActif()));
    }

    @Override
    public boolean estEnVigueur(LocataireId locataire, String sujet, String methode, int generation) {
        Etat etat = comptes.get(List.of(locataire, sujet, methode));
        return etat != null && etat.generation() == generation && etat.estUtilisateurActif() && etat.estModeActif();
    }
}
