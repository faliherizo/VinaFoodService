package ca.vinaitsolution.vinafoodservice.finance.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.ParametresBudgetDemande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.RemplacerParametresBudgetCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.RemplacerParametresBudgetGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/** Seuils d'alerte de l'écart au budget (VF-22, EF-52), données du tenant versionnées (ADR 0005) ; lus avec les références. */
@RestController
public class ParametresBudgetController {

    private static final String PROBLEME = "application/problem+json";
    private static final String VERSION_LUE = "Version lue (ETag des seuils ; \"0\" la première fois)";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final RemplacerParametresBudgetGestionnaire remplacement;

    public ParametresBudgetController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                      RemplacerParametresBudgetGestionnaire remplacement) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.remplacement = remplacement;
    }

    @PutMapping(BudgetsController.CHEMIN + "/parametres")
    @Operation(operationId = "remplacerParametresBudget", summary = "Remplace les seuils d'avertissement et critique, sur la version lue")
    @ApiResponse(responseCode = "204", description = "Seuils enregistrés ; nouvelle version en ETag")
    @ApiResponse(responseCode = "400", description = "Seuil invalide", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Version dépassée", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> remplacerParametresBudget(@Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                    description = VERSION_LUE)
            // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
            @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                                          @RequestBody ParametresBudgetDemande demande) {
        long version = remplacement.traiter(new RemplacerParametresBudgetCommande(contexte.locataireId(),
                VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)), new RemplacerParametresBudgetCommande.Seuils(
                Optional.ofNullable(demande.seuilAvertissement()), Optional.ofNullable(demande.seuilCritique())), utilisateur.acteur()))
                .version();
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(version))).build();
    }
}
