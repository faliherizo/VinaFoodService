package ca.vinaitsolution.vinafoodservice.finance.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.ConsommationBudgetDemande;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.ConsommationBudgetReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.ReferencesBudgetsReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.mappeur.BudgetsApiMappeur;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ConsulterConsommationRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ReferencesBudgetsRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ConsulterConsommationGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ReferencesBudgetsGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/**
 * Consommation des budgets (VF-22, EF-51, EF-52 ; ADR 0104) : budget, engagé, réalisé, à payer, débours, disponible et écart au
 * budget du jour, par site et par période, statués selon les seuils du tenant ; limitée aux sites de la portée (ADR 0101).
 */
@RestController
public class ConsommationBudgetsController {

    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ReferencesBudgetsGestionnaire references;
    private final ConsulterConsommationGestionnaire consommation;

    public ConsommationBudgetsController(ContexteLocataire contexte, ReferencesBudgetsGestionnaire references,
                                         ConsulterConsommationGestionnaire consommation) {
        this.contexte = contexte;
        this.references = references;
        this.consommation = consommation;
    }

    @GetMapping(BudgetsController.CHEMIN + "/references")
    @Operation(operationId = "lireReferencesBudgets", summary = "Calendrier, sites de la portée et leur prestataire, fréquences, seuils d'alerte")
    @ApiResponse(responseCode = "200", description = "Repères de l'écran des budgets")
    public ReferencesBudgetsReponse lireReferencesBudgets() {
        return BudgetsApiMappeur.references(references.traiter(new ReferencesBudgetsRequete(contexte.locataireId())));
    }

    @GetMapping(BudgetsController.CHEMIN + "/consommation")
    @Operation(operationId = "consulterConsommationBudgets", summary = "Consommation des budgets d'un exercice, par site et par période")
    @ApiResponse(responseCode = "200", description = "Indicateurs d'ensemble, par site et par période, avec leurs facteurs")
    @ApiResponse(responseCode = "400", description = "Exercice ou fréquence invalide", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Site filtré hors portée", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ConsommationBudgetReponse consulterConsommationBudgets(@ParameterObject @ModelAttribute ConsommationBudgetDemande demande) {
        return BudgetsApiMappeur.consommation(consommation.traiter(new ConsulterConsommationRequete(contexte.locataireId(),
                Optional.ofNullable(demande.exercice()), new ConsulterConsommationRequete.Filtre(Optional.ofNullable(demande.siteId()),
                Optional.ofNullable(demande.prestataireId()), Optional.ofNullable(demande.frequence())))));
    }
}
