package ca.vinaitsolution.vinafoodservice.pilotage.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.PlafondCourrielsDemande;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.PlafondCourrielsReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.FixerPlafondCourrielsCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.FixerPlafondCourrielsGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.PlafondCourrielsRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.LirePlafondCourrielsGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PlafondCourrielsVue;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Plafond quotidien des courriels d'avis par personne (VF-59, ADR 0186) : {@code pilotage.alertes.configurer} sur tout le tenant. */
@RestController
public class PlafondCourrielsAvisController {

    static final String PLAFOND = AvisAlertesController.AVIS + "/plafond-courriels";
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final LirePlafondCourrielsGestionnaire lecture;
    private final FixerPlafondCourrielsGestionnaire fixation;

    public PlafondCourrielsAvisController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, LirePlafondCourrielsGestionnaire lecture,
                                          FixerPlafondCourrielsGestionnaire fixation) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.fixation = fixation;
    }

    @GetMapping(PLAFOND)
    @Operation(operationId = "lirePlafondCourrielsAvis", summary = "Plafond quotidien des courriels d'avis par personne (EF-47)")
    public PlafondCourrielsReponse lire() {
        PlafondCourrielsVue vue = lecture.traiter(new PlafondCourrielsRequete(contexte.locataireId()));
        return new PlafondCourrielsReponse(vue.plafondQuotidien(), vue.minimum(), vue.maximum());
    }

    @PutMapping(PLAFOND)
    @Operation(operationId = "fixerPlafondCourrielsAvis", summary = "Fixe le plafond quotidien des courriels d'avis par personne (EF-47)")
    @ApiResponse(responseCode = "204", description = "Plafond fixé, consigné au journal de configuration")
    @ApiResponse(responseCode = "400", description = "Plafond absent ou hors des bornes", content = @Content(
            mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Configuration des alertes limitée à des sites", content = @Content(
            mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> fixer(@RequestBody(required = false) PlafondCourrielsDemande demande) {
        fixation.traiter(new FixerPlafondCourrielsCommande(contexte.locataireId(), demande == null ? null : demande.plafondQuotidien(),
                utilisateur.acteur()));
        return ResponseEntity.noContent().build();
    }
}
