package ca.vinaitsolution.vinafoodservice.finance.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.ImputationEnRepriseReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.ImputationsEnRepriseDemande;
import ca.vinaitsolution.vinafoodservice.finance.api.mappeur.BudgetsApiMappeur;
import ca.vinaitsolution.vinafoodservice.finance.api.mappeur.FinanceApiMappeur;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.RelancerImputationCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.RelancerImputationGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ListerImputationsEnEchecRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ListerImputationsEnEchecGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

/**
 * File de reprise des imputations budgétaires en échec (VF-41, EF-51 ; ADR 0169) : état lisible de chaque fait consigné, et relance
 * d'une imputation abandonnée. Réservée à la personne qui paramètre la finance.
 */
@RestController
@RequestMapping(BudgetsController.CHEMIN + "/imputations")
public class ImputationsEnRepriseController {

    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ListerImputationsEnEchecGestionnaire liste;
    private final RelancerImputationGestionnaire relance;

    public ImputationsEnRepriseController(ContexteLocataire contexte, ListerImputationsEnEchecGestionnaire liste,
                                          RelancerImputationGestionnaire relance) {
        this.contexte = contexte;
        this.liste = liste;
        this.relance = relance;
    }

    @GetMapping
    @Operation(operationId = "listerImputationsEnReprise", summary = "Imputations budgétaires en échec et leur reprise, des plus récentes aux plus anciennes")
    @ApiResponse(responseCode = "200", description = "Page de la file de reprise")
    @ApiResponse(responseCode = "400", description = "État invalide", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public PageReponse<ImputationEnRepriseReponse> listerImputationsEnReprise(@ParameterObject @ModelAttribute ImputationsEnRepriseDemande demande) {
        return FinanceApiMappeur.page(liste.traiter(new ListerImputationsEnEchecRequete(contexte.locataireId(),
                Optional.ofNullable(demande.etat()), FinanceApiMappeur.pagination(demande.page(), demande.taille()))),
                BudgetsApiMappeur::imputation);
    }

    @PostMapping("/{id}/relance")
    @Operation(operationId = "relancerImputation", summary = "Relance une imputation abandonnée : essai au prochain passage")
    @ApiResponse(responseCode = "204", description = "Imputation remise en attente")
    @ApiResponse(responseCode = "404", description = "Imputation absente du tenant", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Imputation en attente ou déjà reprise", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> relancerImputation(@PathVariable UUID id) {
        relance.traiter(new RelancerImputationCommande(contexte.locataireId(), id));
        return ResponseEntity.noContent().build();
    }
}
