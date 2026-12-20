package ca.vinaitsolution.vinafoodservice.finance.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.BudgetCreeReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.BudgetSaisiDemande;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.RevisionBudgetDemande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.ReviserBudgetCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.SaisirBudgetCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.ReviserBudgetGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.SaisirBudgetGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetCreeVue;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Saisie d'un budget (VF-22, EF-51) : création pour un site et un exercice, puis chaque nouvelle répartition est une révision en
 * brouillon, sur la version lue ; l'approbation, séparée, revient à une autre personne.
 */
@RestController
public class SaisieBudgetsController {

    private static final String PROBLEME = "application/problem+json";
    private static final String VERSION_LUE = BudgetsController.VERSION_LUE;

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final SaisirBudgetGestionnaire saisie;
    private final ReviserBudgetGestionnaire revision;

    public SaisieBudgetsController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, SaisirBudgetGestionnaire saisie,
                                   ReviserBudgetGestionnaire revision) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.saisie = saisie;
        this.revision = revision;
    }

    @PostMapping(BudgetsController.CHEMIN)
    @Operation(operationId = "saisirBudget", summary = "Saisit le budget d'un site pour un exercice et un prestataire, sur sa période de service : douze montants mensuels, en brouillon")
    @ApiResponse(responseCode = "201", description = "Budget créé, révision 1 en brouillon")
    @ApiResponse(responseCode = "400", description = "Saisie invalide, nommée par champ", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Site hors portée", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Budget déjà saisi pour ce site, cet exercice et ce prestataire", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<BudgetCreeReponse> saisirBudget(@RequestBody BudgetSaisiDemande demande) {
        BudgetCreeVue cree = saisie.traiter(new SaisirBudgetCommande(contexte.locataireId(), new SaisirBudgetCommande.Saisie(
                Optional.ofNullable(demande.siteId()), Optional.ofNullable(demande.prestataireId()), Optional.ofNullable(demande.exercice()),
                montants(demande.montants()), Optional.ofNullable(demande.devise()), new SaisirBudgetCommande.Periode(
                Optional.ofNullable(demande.du()), Optional.ofNullable(demande.au()))), utilisateur.acteur()));
        return ResponseEntity.created(URI.create(BudgetsController.CHEMIN + "/" + cree.id()))
                .body(new BudgetCreeReponse(cree.id(), cree.version()));
    }

    @PutMapping(BudgetsController.CHEMIN + BudgetsController.BUDGET)
    @Operation(operationId = "reviserBudget", summary = "Remplace la répartition mensuelle par une nouvelle révision en brouillon, sur la version lue")
    @ApiResponse(responseCode = "204", description = "Révision enregistrée ; nouvelle version en ETag")
    @ApiResponse(responseCode = "400", description = "Montants invalides", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Budget absent du tenant ou hors portée", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Version dépassée", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> reviserBudget(@PathVariable UUID id, @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                    description = VERSION_LUE)
            // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
            @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                              @RequestBody RevisionBudgetDemande demande) {
        long version = revision.traiter(new ReviserBudgetCommande(contexte.locataireId(), id,
                VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)), montants(demande.montants()), utilisateur.acteur()))
                .version();
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(version))).build();
    }

    /** Une liste absente vaut aucune saisie ; un montant {@code null} reste une case vide, nommée par son rang. */
    private static List<Optional<BigDecimal>> montants(List<BigDecimal> montants) {
        return montants == null ? List.of() : montants.stream().map(Optional::ofNullable).toList();
    }
}
