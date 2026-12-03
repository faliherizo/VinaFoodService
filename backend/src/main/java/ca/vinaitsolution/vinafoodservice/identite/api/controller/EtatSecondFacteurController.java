package ca.vinaitsolution.vinafoodservice.identite.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.EtatSecondFacteurReponse;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.LireSecondFacteurRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.LireSecondFacteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.EtatSecondFacteurVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Second facteur de la personne connectée par une session de la plateforme : actif ou non, codes de secours restants. */
@RestController
@RequestMapping(SecondFacteurController.RACINE)
public class EtatSecondFacteurController {

    private final ContexteLocataire locataire;
    private final ContexteUtilisateur utilisateur;
    private final LireSecondFacteurGestionnaire lecture;

    public EtatSecondFacteurController(ContexteLocataire locataire, ContexteUtilisateur utilisateur, LireSecondFacteurGestionnaire lecture) {
        this.locataire = locataire;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
    }

    @GetMapping
    public EtatSecondFacteurReponse etat() {
        EtatSecondFacteurVue vue = lecture.traiter(new LireSecondFacteurRequete(locataire.locataireId(),
                new SujetUtilisateur(utilisateur.acteur().sujet()))).orElseThrow();
        return new EtatSecondFacteurReponse(vue.estActif(), vue.codesSecoursRestants());
    }
}
