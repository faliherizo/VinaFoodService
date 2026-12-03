package ca.vinaitsolution.vinafoodservice.identite.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteSession;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.SessionLocaleReponse;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.RenouvelerSessionLocaleCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.RenouvelerSessionLocaleGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.SessionLocaleVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.ConnexionRefusee;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AdresseReseau;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MethodeAuthentification;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Renouvellement d'une session locale ouverte (ADR 0039), réservé à son titulaire : après activité, échéance au plus tôt du délai
 * d'inactivité et de la durée absolue comptée depuis l'authentification d'origine, reconduite telle quelle.
 */
@RestController
@RequestMapping(ConnexionLocaleController.RACINE)
public class SessionLocaleController {

    private final ContexteLocataire locataire;
    private final ContexteUtilisateur utilisateur;
    private final ContexteSession session;
    private final RenouvelerSessionLocaleGestionnaire renouvellement;

    public SessionLocaleController(ContexteLocataire locataire, ContexteUtilisateur utilisateur, ContexteSession session,
                                   RenouvelerSessionLocaleGestionnaire renouvellement) {
        this.locataire = locataire;
        this.utilisateur = utilisateur;
        this.session = session;
        this.renouvellement = renouvellement;
    }

    @PostMapping("/renouvellement")
    @ResponseStatus(HttpStatus.CREATED)
    public SessionLocaleReponse renouveler(HttpServletRequest requete) {
        MethodeAuthentification methode = MethodeAuthentification.parCode(session.methode()).orElseThrow(ConnexionRefusee::new);
        SessionLocaleVue nouvelle = renouvellement.traiter(new RenouvelerSessionLocaleCommande(locataire.locataireId(),
                new SujetUtilisateur(utilisateur.acteur().sujet()), session.authentifieLe().orElseThrow(ConnexionRefusee::new), methode,
                session.avecSecondFacteur(), AdresseReseau.lire(requete.getRemoteAddr())));
        return new SessionLocaleReponse(nouvelle.jeton(), nouvelle.expireLe());
    }
}
