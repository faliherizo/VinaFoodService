package ca.vinaitsolution.vinafoodservice.finance.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.LotTransfertReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.LotsTransferablesDemande;
import ca.vinaitsolution.vinafoodservice.finance.api.mappeur.FinanceApiMappeur;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ListerLotsTransferablesRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ListerLotsTransferablesGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;

/** Lots en stock qu'un envoi de transfert peut désigner (VF-58 ; ADR 0185). */
@RestController
public class LotsTransfertController {

    static final String CHEMIN = ReferencesFinanceController.CHEMIN + "/lots-transferables";
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ListerLotsTransferablesGestionnaire lots;

    public LotsTransfertController(ContexteLocataire contexte, ListerLotsTransferablesGestionnaire lots) {
        this.contexte = contexte;
        this.lots = lots;
    }

    @GetMapping(CHEMIN)
    @Operation(operationId = "listerLotsTransferables", summary = "Lots en stock d'une denrée au site émetteur, premier périmé d'abord "
            + "(au plus 100), que l'envoi d'un transfert peut désigner (VF-58)")
    @ApiResponse(responseCode = "200", description = "Lots en stock et leur quantité restante")
    @ApiResponse(responseCode = "400", description = "Site ou denrée manquant", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Site absent du tenant ou hors de la portée d'envoi", content = @Content(
            mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public List<LotTransfertReponse> listerLotsTransferables(@ParameterObject @ModelAttribute LotsTransferablesDemande demande) {
        return lots.traiter(new ListerLotsTransferablesRequete(contexte.locataireId(), Optional.ofNullable(demande.siteId()),
                Optional.ofNullable(demande.denreeId()))).stream().map(FinanceApiMappeur::lot).toList();
    }
}
