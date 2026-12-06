package ca.vinaitsolution.vinafoodservice.finance.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.CompteAPayerReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.ComptesAPayerDemande;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.EcritureBudgetReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.EcrituresBudgetDemande;
import ca.vinaitsolution.vinafoodservice.finance.api.mappeur.BudgetsApiMappeur;
import ca.vinaitsolution.vinafoodservice.finance.api.mappeur.FinanceApiMappeur;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ListerComptesAPayerRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ListerEcrituresRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ListerEcrituresGestionnaire;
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
 * Journal immuable des écritures budgétaires (VF-22, EF-51) : engagements, comptes à payer, débours, charges internes et ajustements,
 * et comptes à payer par facture avec leur solde ; limités aux sites de la portée.
 */
@RestController
public class JournalBudgetsController {

    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ListerEcrituresGestionnaire liste;

    public JournalBudgetsController(ContexteLocataire contexte, ListerEcrituresGestionnaire liste) {
        this.contexte = contexte;
        this.liste = liste;
    }

    @GetMapping(BudgetsController.CHEMIN + "/ecritures")
    @Operation(operationId = "listerEcrituresBudget", summary = "Écritures d'un exercice, récentes d'abord, montants signés")
    @ApiResponse(responseCode = "200", description = "Page des écritures")
    @ApiResponse(responseCode = "400", description = "Exercice ou nature invalide", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Site filtré hors portée", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public PageReponse<EcritureBudgetReponse> listerEcrituresBudget(@ParameterObject @ModelAttribute EcrituresBudgetDemande demande) {
        return FinanceApiMappeur.page(liste.traiter(new ListerEcrituresRequete(contexte.locataireId(), new ListerEcrituresRequete.Filtre(
                Optional.ofNullable(demande.exercice()), Optional.ofNullable(demande.siteId()), Optional.ofNullable(demande.nature())),
                FinanceApiMappeur.pagination(demande.page(), demande.taille()))), BudgetsApiMappeur::ecriture);
    }

    @GetMapping(BudgetsController.CHEMIN + "/comptes-a-payer")
    @Operation(operationId = "listerComptesAPayer", summary = "Factures d'un exercice : montant, débours constatés et solde à payer")
    @ApiResponse(responseCode = "200", description = "Page des comptes à payer, récents d'abord")
    @ApiResponse(responseCode = "400", description = "Exercice invalide", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Site filtré hors portée", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public PageReponse<CompteAPayerReponse> listerComptesAPayer(@ParameterObject @ModelAttribute ComptesAPayerDemande demande) {
        return FinanceApiMappeur.page(liste.traiter(new ListerComptesAPayerRequete(contexte.locataireId(), new ListerEcrituresRequete.Filtre(
                Optional.ofNullable(demande.exercice()), Optional.ofNullable(demande.siteId()), Optional.empty()),
                FinanceApiMappeur.pagination(demande.page(), demande.taille()))), BudgetsApiMappeur::compteAPayer);
    }
}
