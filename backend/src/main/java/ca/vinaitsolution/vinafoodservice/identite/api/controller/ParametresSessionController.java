package ca.vinaitsolution.vinafoodservice.identite.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.ParametresSessionDemande;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.ParametresSessionReponse;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.DefinirParametresSessionCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.DefinirParametresSessionGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.LireParametresSessionRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.LireParametresSessionGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.ParametresSessionVue;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Délai d'inactivité du tenant (B.8.3, ST-25) : lu par toute session du tenant, qui l'applique ; défini par l'administrateur des accès.
 */
@RestController
public class ParametresSessionController {

    static final String ADMINISTRATION = "/api/v1/acces/session";
    static final String SESSION = "/api/v1/connexion/session";

    private final ContexteLocataire contexte;
    private final LireParametresSessionGestionnaire lecture;
    private final DefinirParametresSessionGestionnaire definition;

    public ParametresSessionController(ContexteLocataire contexte, LireParametresSessionGestionnaire lecture,
                                       DefinirParametresSessionGestionnaire definition) {
        this.contexte = contexte;
        this.lecture = lecture;
        this.definition = definition;
    }

    @GetMapping({ADMINISTRATION, SESSION})
    public ParametresSessionReponse lire() {
        ParametresSessionVue vue = lecture.traiter(new LireParametresSessionRequete(contexte.locataireId())).orElseThrow();
        return new ParametresSessionReponse(vue.inactiviteMinutes(), vue.dureeAbsolueMinutes());
    }

    @PostMapping(ADMINISTRATION)
    public ResponseEntity<Void> definir(@RequestBody ParametresSessionDemande demande) {
        definition.traiter(new DefinirParametresSessionCommande(contexte.locataireId(), demande.inactiviteMinutes(),
                demande.dureeAbsolueMinutes(), demande.estDureeAbsolueFournie()));
        return ResponseEntity.noContent().build();
    }
}
