package ca.vinaitsolution.vinafoodservice.identite.api.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteSession;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.Reauthentification;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.ConnexionRefusee;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AdresseReseau;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MethodeAuthentification;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MotDePasse;

/**
 * Preuve de ré-authentification d'une requête : méthode de la session de la plateforme, mot de passe ressaisi, adresse source établie
 * par Tomcat (répartiteur seul, ADR 0044). Une méthode inconnue du jeton vaut un refus.
 */
public final class ReauthentificationMappeur {

    private ReauthentificationMappeur() {
    }

    public static Reauthentification preuve(ContexteSession session, String motDePasse, String adresseSource) {
        MethodeAuthentification methode = MethodeAuthentification.parCode(session.methode()).orElseThrow(ConnexionRefusee::new);
        return new Reauthentification(methode, new MotDePasse(motDePasse), AdresseReseau.lire(adresseSource));
    }
}
