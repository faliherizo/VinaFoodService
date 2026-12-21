package ca.vinaitsolution.vinafoodservice.pilotage.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.CanalAvisDemande;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.CanalAvisReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.ChoisirCanalAvisCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.ChoisirCanalAvisGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.MonCanalAvisRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.LireMonCanalAvisGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.CanalAvisVue;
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

import java.util.Objects;

/**
 * Canal de mes avis d'alertes (VF-59, ADR 0186) : toute session du tenant, pour elle-même seulement. Les avis restent dans
 * l'application ; le résumé par courriel exige un consentement explicite et une adresse nominative du compte.
 */
@RestController
public class CanalAvisController {

    static final String CANAL = AvisAlertesController.AVIS + "/canal";
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final LireMonCanalAvisGestionnaire lecture;
    private final ChoisirCanalAvisGestionnaire choix;

    public CanalAvisController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, LireMonCanalAvisGestionnaire lecture,
                               ChoisirCanalAvisGestionnaire choix) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.choix = choix;
    }

    @GetMapping(CANAL)
    @Operation(operationId = "lireMonCanalAvisAlertes", summary = "Canal de mes avis d'alertes : adresse, consentement, langue (EF-47)")
    public CanalAvisReponse lire() {
        CanalAvisVue vue = lecture.traiter(new MonCanalAvisRequete(contexte.locataireId(), utilisateur.acteur()));
        return new CanalAvisReponse(vue.adresse().orElse(null), vue.courriel(), vue.consentiLe().orElse(null), vue.retireLe().orElse(null),
                vue.langue(), vue.plafondQuotidien());
    }

    @PutMapping(CANAL)
    @Operation(operationId = "choisirMonCanalAvisAlertes", summary = "Consent au résumé de mes avis par courriel, ou le retire (EF-47)")
    @ApiResponse(responseCode = "204", description = "Canal enregistré : consentement donné ou retiré")
    @ApiResponse(responseCode = "400", description = "Choix absent, consentement non coché, langue inconnue", content = @Content(
            mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "Aucune adresse courriel nominative connue du compte", content = @Content(
            mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> choisir(@RequestBody(required = false) CanalAvisDemande demande) {
        CanalAvisDemande corps = Objects.requireNonNullElse(demande, new CanalAvisDemande(null, null, null));
        choix.traiter(new ChoisirCanalAvisCommande(contexte.locataireId(), utilisateur.acteur(),
                new ChoisirCanalAvisCommande.Choix(corps.courriel(), corps.consentement(), corps.langue())));
        return ResponseEntity.noContent().build();
    }
}
