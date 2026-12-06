package ca.vinaitsolution.vinafoodservice.finance.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.ApprouverBudgetCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.ApprouverBudgetGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

/** Approbation d'une révision de budget (VF-22, EF-51) : par une autre personne que son auteur (séparation des tâches). */
@RestController
public class ApprobationBudgetController {

    private static final String PROBLEME = "application/problem+json";
    private static final String VERSION_LUE = BudgetsController.VERSION_LUE;

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final ApprouverBudgetGestionnaire approbation;

    public ApprobationBudgetController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, ApprouverBudgetGestionnaire approbation) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.approbation = approbation;
    }

    @PostMapping(BudgetsController.CHEMIN + BudgetsController.BUDGET + "/approbation")
    @Operation(operationId = "approuverBudget", summary = "Approuve la révision courante d'un budget, sur la version lue")
    @ApiResponse(responseCode = "204", description = "Révision approuvée : elle devient le budget de référence ; nouvelle version en ETag")
    @ApiResponse(responseCode = "404", description = "Budget absent du tenant ou hors portée", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Révision déjà approuvée, approbation par son auteur ou version dépassée", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> approuverBudget(@PathVariable UUID id, @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                    description = VERSION_LUE)
            // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
            @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond) {
        long version = approbation.traiter(new ApprouverBudgetCommande(contexte.locataireId(), id,
                VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)), utilisateur.acteur())).version();
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(version))).build();
    }
}
