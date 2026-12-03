package ca.vinaitsolution.vinafoodservice.locataire.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.locataire.api.dto.OrganisationListeeReponse;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.ListerOrganisationsRequete;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.ListerOrganisationsGestionnaire;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Liste publique des organisations proposées au choix avant la connexion (MT-12 b, règle 7) : masquées par défaut. */
@RestController
@RequestMapping("/api/v1/connexion/organisations")
public class OrganisationsConnexionController {

    private final ListerOrganisationsGestionnaire liste;

    public OrganisationsConnexionController(ListerOrganisationsGestionnaire liste) {
        this.liste = liste;
    }

    @GetMapping
    @ReferentielBorne
    public List<OrganisationListeeReponse> lister() {
        return liste.traiter(new ListerOrganisationsRequete()).stream()
                .map(vue -> new OrganisationListeeReponse(vue.code(), vue.nom())).toList();
    }
}
