package ca.vinaitsolution.vinafoodservice.identite.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteSession;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.ProtectionAdministrationDemande;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.ProtectionAdministrationReponse;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.DefinirProtectionAdministrationCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.DefinirProtectionAdministrationGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.LireProtectionAdministrationRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.LireProtectionAdministrationGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.ProtectionAdministrationVue;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Second facteur de l'administration du tenant (ENF-10, ADR 0111) : lu sous {@code identite.lire}, remplacé sous
 * {@code identite.administrer} ; la session qui l'exige doit en porter la preuve.
 */
@RestController
@RequestMapping(ProtectionAdministrationController.CHEMIN)
public class ProtectionAdministrationController {

    static final String CHEMIN = RoleController.ACCES + "/protection-administration";

    private final ContexteLocataire contexte;
    private final ContexteSession session;
    private final LireProtectionAdministrationGestionnaire lecture;
    private final DefinirProtectionAdministrationGestionnaire definition;

    public ProtectionAdministrationController(ContexteLocataire contexte, ContexteSession session,
                                              LireProtectionAdministrationGestionnaire lecture,
                                              DefinirProtectionAdministrationGestionnaire definition) {
        this.contexte = contexte;
        this.session = session;
        this.lecture = lecture;
        this.definition = definition;
    }

    @GetMapping
    public ProtectionAdministrationReponse lire() {
        ProtectionAdministrationVue vue = lecture.traiter(new LireProtectionAdministrationRequete(contexte.locataireId())).orElseThrow();
        return new ProtectionAdministrationReponse(vue.secondFacteurExige(), vue.preuve());
    }

    @PutMapping
    public ResponseEntity<Void> definir(@RequestBody ProtectionAdministrationDemande demande) {
        definition.traiter(new DefinirProtectionAdministrationCommande(contexte.locataireId(), demande.secondFacteurExige(),
                demande.preuve(), session.preuves()));
        return ResponseEntity.noContent().build();
    }
}
