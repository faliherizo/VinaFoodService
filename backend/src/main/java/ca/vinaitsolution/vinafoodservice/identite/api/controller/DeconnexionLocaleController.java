package ca.vinaitsolution.vinafoodservice.identite.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteSession;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.SessionLocaleCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.FermerSessionsLocalesGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MethodeAuthentification;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Déconnexion côté serveur d'une session locale (ASVS V7.4.1) : toutes les sessions locales du compte sont fermées. */
@RestController
@RequestMapping(ConnexionLocaleController.RACINE)
public class DeconnexionLocaleController {

    private final ContexteLocataire locataire;
    private final ContexteUtilisateur utilisateur;
    private final ContexteSession session;
    private final FermerSessionsLocalesGestionnaire fermeture;

    public DeconnexionLocaleController(ContexteLocataire locataire, ContexteUtilisateur utilisateur, ContexteSession session,
                                       FermerSessionsLocalesGestionnaire fermeture) {
        this.session = session;
        this.locataire = locataire;
        this.utilisateur = utilisateur;
        this.fermeture = fermeture;
    }

    @PostMapping("/deconnexion")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deconnecter() {
        MethodeAuthentification methode = MethodeAuthentification.parCode(session.methode()).orElse(MethodeAuthentification.LOCALE);
        fermeture.traiter(new SessionLocaleCommande(locataire.locataireId(), new SujetUtilisateur(utilisateur.acteur().sujet()), methode));
    }
}
