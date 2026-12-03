package ca.vinaitsolution.vinafoodservice.locataire.api.controller;

import ca.vinaitsolution.vinafoodservice.locataire.api.dto.OrganisationConnexionReponse;
import ca.vinaitsolution.vinafoodservice.locataire.api.mappeur.FournisseurIdentiteApiMappeur;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.LireOrganisationRequete;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.LireOrganisationGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.OrganisationIntrouvable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Lecture publique, par lien direct, de l'organisation vers laquelle se connecter (MT-12, règle 7), visible ou non dans la liste. */
@RestController
@RequestMapping("/api/v1/connexion/organisations/{code}")
public class OrganisationConnexionController {

    private final LireOrganisationGestionnaire lecture;

    public OrganisationConnexionController(LireOrganisationGestionnaire lecture) {
        this.lecture = lecture;
    }

    @GetMapping
    public OrganisationConnexionReponse lire(@PathVariable String code) {
        return lecture.traiter(new LireOrganisationRequete(code)).map(FournisseurIdentiteApiMappeur::organisation)
                .orElseThrow(OrganisationIntrouvable::new);
    }
}
