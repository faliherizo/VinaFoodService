package ca.vinaitsolution.vinafoodservice.identite.api.controller;

import ca.vinaitsolution.vinafoodservice.identite.api.dto.SecondFacteurDemande;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.SessionLocaleReponse;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ControlerDebitCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.VerifierSecondFacteurCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ControlerDebitGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.VerifierSecondFacteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.SessionLocaleVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AdresseReseau;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeOrganisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeVerification;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/**
 * Second facteur de la connexion (EF-33, ADR 0045) : route publique où l'on relève le défi remis après le mot de passe — le défi fait
 * foi ; débit limité par origine et par organisation. La session n'est émise qu'ici, hors réseau de l'établissement.
 */
@RestController
@RequestMapping(SecondFacteurController.RACINE)
public class SecondFacteurController {

    public static final String RACINE = "/api/v1/connexion/second-facteur";

    private final ControlerDebitGestionnaire debit;
    private final VerifierSecondFacteurGestionnaire verification;

    public SecondFacteurController(ControlerDebitGestionnaire debit, VerifierSecondFacteurGestionnaire verification) {
        this.debit = debit;
        this.verification = verification;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SessionLocaleReponse verifier(@RequestBody SecondFacteurDemande corps, HttpServletRequest requete) {
        CodeOrganisation organisation = new CodeOrganisation(corps.organisation());
        debit.traiter(new ControlerDebitCommande(requete.getRemoteAddr(), organisation, Optional.empty()));
        SessionLocaleVue session = verification.traiter(new VerifierSecondFacteurCommande(organisation, corps.defi(),
                new CodeVerification(corps.code()), AdresseReseau.lire(requete.getRemoteAddr())));
        return new SessionLocaleReponse(session.jeton(), session.expireLe());
    }
}
