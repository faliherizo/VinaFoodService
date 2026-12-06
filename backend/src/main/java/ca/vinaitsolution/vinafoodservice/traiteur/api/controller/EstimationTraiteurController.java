package ca.vinaitsolution.vinafoodservice.traiteur.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.traiteur.api.dto.CoutTraiteurReponse;
import ca.vinaitsolution.vinafoodservice.traiteur.api.dto.EstimationTraiteurDemande;
import ca.vinaitsolution.vinafoodservice.traiteur.api.mappeur.TraiteurApiMappeur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.EstimerCoutRequete;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire.EstimerCoutGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/** Coût estimé d'une proposition, sans rien enregistrer (VF-30 ; coûts publiés, ADR 0116, 0121). */
@RestController
@RequestMapping(ReferencesTraiteurController.CHEMIN)
public class EstimationTraiteurController {

    /** Type des réponses d'erreur (RFC 9457). */
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final EstimerCoutGestionnaire estimation;

    public EstimationTraiteurController(ContexteLocataire contexte, EstimerCoutGestionnaire estimation) {
        this.contexte = contexte;
        this.estimation = estimation;
    }

    @PostMapping("/estimations")
    @Operation(operationId = "estimerCoutTraiteur", summary = "Chiffre une proposition au site et au jour du service (VF-30)")
    @ApiResponse(responseCode = "200", description = "Coût estimé ; montant nul sans cout.lire sur le site")
    @ApiResponse(responseCode = "400", description = "Site, jour ou proposition invalides, nommés par champ", content = @Content(
            mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public CoutTraiteurReponse estimerCoutTraiteur(@RequestBody EstimationTraiteurDemande demande) {
        return TraiteurApiMappeur.cout(estimation.traiter(new EstimerCoutRequete(contexte.locataireId(), Optional.ofNullable(demande.siteId()),
                Optional.ofNullable(demande.date()), TraiteurApiMappeur.articles(demande.proposition()))));
    }
}
