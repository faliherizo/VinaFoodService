package ca.vinaitsolution.vinafoodservice.prevision.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.prevision.api.dto.PopularitesRepasReponse;
import ca.vinaitsolution.vinafoodservice.prevision.api.mappeur.PopulariteMappeur;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.EstimerPopulariteRequete;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.gestionnaire.EstimerPopulariteGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypePlatId;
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
import java.util.stream.Collectors;

/** Popularité relative des plats d'un repas d'un site, expliquée (VF-17, EF-23 ; ADR 0104, 0126). */
@RestController
@RequestMapping(PopulariteController.CHEMIN)
public class PopulariteController {

    static final String CHEMIN = "/api/v1/prevision";
    /** Type des réponses d'erreur (RFC 9457). */
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final EstimerPopulariteGestionnaire estimation;

    public PopulariteController(ContexteLocataire contexte, EstimerPopulariteGestionnaire estimation) {
        this.contexte = contexte;
        this.estimation = estimation;
    }

    @GetMapping("/popularites")
    @LectureComposeeBornee(borne = "un repas ; fenêtre ≤ 730 jours, portions servies ≤ 25 000 lignes, mets ≤ 1 000 ; configurations ≤ 20")
    @Operation(operationId = "estimerPopularite", summary = "Popularité relative des plats d'un repas d'un site, expliquée (VF-17)")
    @ApiResponse(responseCode = "200", description = "Configurations observées et popularité de celle demandée (ou de la plus observée)")
    @ApiResponse(responseCode = "400", description = "Plus de 8 types de plat offerts ensemble", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Site absent du tenant ou hors de la portée de lecture", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "Historique trop vaste (portions servies ou mets au-delà des bornes)",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public PopularitesRepasReponse estimerPopularite(@RequestParam UUID siteId, @RequestParam UUID typeRepasId,
                                                     @RequestParam(required = false) LocalDate jour,
                                                     @RequestParam(required = false) List<UUID> typesPlat) {
        return PopulariteMappeur.popularites(estimation.traiter(new EstimerPopulariteRequete(contexte.locataireId(), new SiteId(siteId),
                new TypeRepasId(typeRepasId), Optional.ofNullable(jour), Optional.ofNullable(typesPlat).orElseGet(List::of).stream()
                .map(TypePlatId::new).collect(Collectors.toSet()))));
    }
}
