package ca.vinaitsolution.vinafoodservice.prevision.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.prevision.api.dto.QuantitesRecommandeesReponse;
import ca.vinaitsolution.vinafoodservice.prevision.api.mappeur.QuantitesMappeur;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.RecommanderQuantitesRequete;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.gestionnaire.RecommanderQuantitesGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypeRepasId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Quantités recommandées des mets d'un repas d'un site, expliquées (VF-18, EF-25, EF-64 ; ADR 0104, 0138). */
@RestController
@RequestMapping(QuantitesRecommandeesController.CHEMIN)
public class QuantitesRecommandeesController {

    static final String CHEMIN = "/api/v1/prevision";

    /** Type des réponses d'erreur (RFC 9457). */
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final RecommanderQuantitesGestionnaire recommandation;

    public QuantitesRecommandeesController(ContexteLocataire contexte, RecommanderQuantitesGestionnaire recommandation) {
        this.contexte = contexte;
        this.recommandation = recommandation;
    }

    @GetMapping("/quantites")
    @LectureComposeeBornee(borne = "un repas : mets ≤ 30 demandés plus ceux du menu ; présences d'un jour ; popularité et consommation "
            + "sous les bornes de la production (25 000 portions servies)")
    @Operation(operationId = "recommanderQuantites", summary = "Quantités recommandées des mets d'un repas d'un site, expliquées (VF-18)")
    @ApiResponse(responseCode = "200", description = "Mets du menu approuvé puis mets demandés, chacun avec sa quantité et ses facteurs")
    @ApiResponse(responseCode = "400", description = "Plus de 30 mets demandés (champ recettes)", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Site absent du tenant ou hors de la portée de lecture", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "Historique trop vaste (portions servies ou mets au-delà des bornes)",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public QuantitesRecommandeesReponse recommanderQuantites(@RequestParam UUID siteId, @RequestParam UUID typeRepasId,
                                                             @RequestParam(required = false) LocalDate jour,
                                                             @RequestParam(required = false) List<UUID> recettes) {
        return QuantitesMappeur.quantites(recommandation.traiter(new RecommanderQuantitesRequete(contexte.locataireId(),
                new SiteId(siteId), new TypeRepasId(typeRepasId), Optional.ofNullable(jour),
                Optional.ofNullable(recettes).orElseGet(List::of).stream().distinct().map(RecetteId::new).toList())));
    }
}
