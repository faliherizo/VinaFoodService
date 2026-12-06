package ca.vinaitsolution.vinafoodservice.finance.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.BudgetDetailReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.BudgetReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.BudgetsDemande;
import ca.vinaitsolution.vinafoodservice.finance.api.mappeur.BudgetsApiMappeur;
import ca.vinaitsolution.vinafoodservice.finance.api.mappeur.FinanceApiMappeur;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.LireBudgetRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ListerBudgetsRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.LireBudgetGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ListerBudgetsGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetDetailVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.BudgetIntrouvable;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

/** Budgets par site et exercice (VF-22, EF-51, EF-52) : liste de la portée de lecture et détail d'un budget avec ses révisions. */
@RestController
@RequestMapping(BudgetsController.CHEMIN)
public class BudgetsController {

    static final String CHEMIN = "/api/v1/finance/budgets";
    static final String BUDGET = "/{id}";
    static final String VERSION_LUE = "Version lue (ETag du budget)";
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ListerBudgetsGestionnaire liste;
    private final LireBudgetGestionnaire detail;

    public BudgetsController(ContexteLocataire contexte, ListerBudgetsGestionnaire liste, LireBudgetGestionnaire detail) {
        this.contexte = contexte;
        this.liste = liste;
        this.detail = detail;
    }

    @GetMapping
    @Operation(operationId = "listerBudgets", summary = "Budgets des sites de la portée, par exercice, site et état")
    @ApiResponse(responseCode = "200", description = "Page des budgets, par site puis exercice")
    @ApiResponse(responseCode = "400", description = "Exercice ou état invalide", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Site filtré hors portée", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public PageReponse<BudgetReponse> listerBudgets(@ParameterObject @ModelAttribute BudgetsDemande demande) {
        return FinanceApiMappeur.page(liste.traiter(new ListerBudgetsRequete(contexte.locataireId(), new ListerBudgetsRequete.Filtre(
                Optional.ofNullable(demande.exercice()), Optional.ofNullable(demande.siteId()), Optional.ofNullable(demande.etat())),
                FinanceApiMappeur.pagination(demande.page(), demande.taille()))), BudgetsApiMappeur::budget);
    }

    @GetMapping(BUDGET)
    @Operation(operationId = "lireBudget", summary = "Budget, montants mensuels courants et approuvés, révisions ; la version est rendue en ETag")
    @ApiResponse(responseCode = "200", description = "Budget d'un site de la portée")
    @ApiResponse(responseCode = "404", description = "Budget absent du tenant ou hors portée", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<BudgetDetailReponse> lireBudget(@PathVariable UUID id) {
        BudgetDetailVue vue = detail.traiter(new LireBudgetRequete(contexte.locataireId(), id)).orElseThrow(BudgetIntrouvable::new);
        return ResponseEntity.ok().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(vue.budget().version())))
                .body(BudgetsApiMappeur.detail(vue));
    }
}
