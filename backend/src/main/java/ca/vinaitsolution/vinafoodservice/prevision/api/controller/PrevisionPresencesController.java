package ca.vinaitsolution.vinafoodservice.prevision.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.prevision.api.dto.PrevisionPresencesReponse;
import ca.vinaitsolution.vinafoodservice.prevision.api.dto.TypesPrevisionReponse;
import ca.vinaitsolution.vinafoodservice.prevision.api.mappeur.PrevisionPresencesMappeur;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.ListerTypesPrevisionRequete;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.PrevoirPresencesRequete;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.gestionnaire.ListerTypesPrevisionGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.gestionnaire.PrevoirPresencesGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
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
import java.util.UUID;

/** Prévision expliquée des présences et types désignés (VF-16, ADR 0104). */
@RestController
@RequestMapping(PrevisionPresencesController.CHEMIN)
public class PrevisionPresencesController {

    static final String CHEMIN = "/api/v1/prevision";
    /** Type des réponses d'erreur (RFC 9457). */
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final PrevoirPresencesGestionnaire prevision;
    private final ListerTypesPrevisionGestionnaire types;

    public PrevisionPresencesController(ContexteLocataire contexte, PrevoirPresencesGestionnaire prevision,
                                        ListerTypesPrevisionGestionnaire types) {
        this.contexte = contexte;
        this.prevision = prevision;
        this.types = types;
    }

    @GetMapping("/previsions")
    @LectureComposeeBornee(borne = "période de 1 à 31 jours × types de repas désignés")
    @Operation(operationId = "prevoirPresences", summary = "Présences prévues d'un site, par jour et repas, expliquées (VF-16)")
    @ApiResponse(responseCode = "200", description = "Prévision, intervalle, réel, écart, stratégie et facteurs de chaque repas")
    @ApiResponse(responseCode = "400", description = "Période invalide (1 à 31 jours)", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Site absent du tenant ou hors de la portée de lecture", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public PrevisionPresencesReponse prevoirPresences(@RequestParam UUID siteId, @RequestParam LocalDate du,
                                                      @RequestParam LocalDate au) {
        return PrevisionPresencesMappeur.prevision(prevision.traiter(new PrevoirPresencesRequete(contexte.locataireId(),
                new SiteId(siteId), du, au)));
    }

    @GetMapping("/types")
    @ReferentielBorne
    @Operation(operationId = "listerTypesPrevision", summary = "Types de repas, de travaux et d'événements désignés (VF-16)")
    @ApiResponse(responseCode = "200", description = "Valeurs des catalogues désignés, retirées comprises ; liste vide sans désignation")
    public TypesPrevisionReponse listerTypesPrevision() {
        return PrevisionPresencesMappeur.types(types.traiter(new ListerTypesPrevisionRequete(contexte.locataireId())));
    }
}
