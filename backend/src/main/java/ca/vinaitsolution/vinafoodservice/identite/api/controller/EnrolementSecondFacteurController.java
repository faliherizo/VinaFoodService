package ca.vinaitsolution.vinafoodservice.identite.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteSession;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.EnrolementReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.ReauthentificationDemande;
import ca.vinaitsolution.vinafoodservice.identite.api.mappeur.ReauthentificationMappeur;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.DemarrerEnrolementCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.DemarrerEnrolementGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.EnrolementVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Enrôlement du second facteur depuis une session ouverte (ADR 0045), depuis une plage interne et après ressaisie du mot de passe
 * (ASVS V3.7.1) : clé, URL {@code otpauth} et QR rendus une seule fois. La confirmation : {@link ConfirmationEnrolementController}.
 */
@RestController
@RequestMapping(SecondFacteurController.RACINE + "/enrolement")
public class EnrolementSecondFacteurController {

    private final ContexteLocataire locataire;
    private final ContexteUtilisateur utilisateur;
    private final ContexteSession session;
    private final DemarrerEnrolementGestionnaire demarrage;

    public EnrolementSecondFacteurController(ContexteLocataire locataire, ContexteUtilisateur utilisateur, ContexteSession session,
                                             DemarrerEnrolementGestionnaire demarrage) {
        this.locataire = locataire;
        this.utilisateur = utilisateur;
        this.session = session;
        this.demarrage = demarrage;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EnrolementReponse demarrer(@RequestBody ReauthentificationDemande corps, HttpServletRequest requete) {
        EnrolementVue vue = demarrage.traiter(new DemarrerEnrolementCommande(locataire.locataireId(),
                new SujetUtilisateur(utilisateur.acteur().sujet()),
                ReauthentificationMappeur.preuve(session, corps.motDePasse(), requete.getRemoteAddr())));
        return new EnrolementReponse(vue.cle(), vue.uri(), vue.qr());
    }
}
