package ca.vinaitsolution.vinafoodservice.pilotage.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.AbonnementAlertesDemande;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.MesAbonnementsReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.api.mappeur.AbonnementsAlertesMappeur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.RemplacerMesAbonnementsCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.RemplacerMesAbonnementsGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.MesAbonnementsRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.LireMesAbonnementsGestionnaire;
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


/** Mon abonnement aux alertes métier (VF-50, ADR 0178) : toute session du tenant ; types dont je lis la source, sites de ma portée. */
@RestController
public class MesAbonnementsAlertesController {

    static final String ABONNEMENTS = AlertesPilotageController.ALERTES + "/abonnements";
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final LireMesAbonnementsGestionnaire lecture;
    private final RemplacerMesAbonnementsGestionnaire remplacement;

    public MesAbonnementsAlertesController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, LireMesAbonnementsGestionnaire lecture,
                                           RemplacerMesAbonnementsGestionnaire remplacement) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.remplacement = remplacement;
    }

    @GetMapping(ABONNEMENTS + "/moi")
    @Operation(operationId = "lireMesAbonnementsAlertes", summary = "Mes cibles d'abonnement aux alertes et les types suivis par site (EF-47)")
    public MesAbonnementsReponse lire() {
        return AbonnementsAlertesMappeur.mesAbonnements(lecture.traiter(new MesAbonnementsRequete(contexte.locataireId(),
                utilisateur.acteur())));
    }

    @PutMapping(ABONNEMENTS + "/moi")
    @Operation(operationId = "remplacerMesAbonnementsAlertes", summary = "Remplace toutes mes cibles d'abonnement aux alertes (EF-47)")
    @ApiResponse(responseCode = "204", description = "Abonnement remplacé (liste vide : désabonnement)")
    @ApiResponse(responseCode = "400", description = "Type absent, inconnu ou non suivi sur le site visé, doublon, plus de 50 cibles",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Site hors portée, inconnu ou d'un autre tenant", content = @Content(
            mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> remplacer(@RequestBody(required = false) AbonnementAlertesDemande demande) {
        remplacement.traiter(new RemplacerMesAbonnementsCommande(contexte.locataireId(), utilisateur.acteur(),
                AbonnementsAlertesMappeur.cibles(demande)));
        return ResponseEntity.noContent().build();
    }
}
