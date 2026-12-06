package ca.vinaitsolution.vinafoodservice.pilotage.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.DenreeAlerteReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.RechercherDenreesAlertesRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.RechercherDenreesAlertesGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;

/** Denrées proposées à qui fixe les niveaux critiques des alertes (VF-14, EF-47). */
@RestController
public class DenreesAlertesController {

    /** Type des réponses d'erreur (RFC 9457). */
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final RechercherDenreesAlertesGestionnaire recherche;

    public DenreesAlertesController(ContexteLocataire contexte, RechercherDenreesAlertesGestionnaire recherche) {
        this.contexte = contexte;
        this.recherche = recherche;
    }

    @GetMapping(AlertesPilotageController.ALERTES + "/denrees")
    @ReferentielBorne
    @Operation(operationId = "rechercherDenreesAlertes", summary = "Au plus 20 denrées actives dont le nom ou le code contient le texte (EF-47)")
    @ApiResponse(responseCode = "400", description = "Texte de moins de 2 ou de plus de 100 caractères", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public List<DenreeAlerteReponse> rechercherDenreesAlertes(@RequestParam(required = false) String texte) {
        return recherche.traiter(new RechercherDenreesAlertesRequete(contexte.locataireId(), Optional.ofNullable(texte))).stream()
                .map(denree -> new DenreeAlerteReponse(denree.id(), denree.nom(), denree.unitePrincipaleId())).toList();
    }
}
