package ca.vinaitsolution.vinafoodservice.menu.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.PopularitesCycleReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.mappeur.PopulariteCycleMappeur;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.PopularitesCycleRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.PopularitesCycleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleIntrouvable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/** Popularité prévue des repas d'un cycle, pour composer selon la popularité (VF-17, EF-24 ; ADR 0104, 0126). */
@RestController
public class PopularitesCycleController {

    /** Type des réponses d'erreur (RFC 9457). */
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final PopularitesCycleGestionnaire popularites;

    public PopularitesCycleController(ContexteLocataire contexte, PopularitesCycleGestionnaire popularites) {
        this.contexte = contexte;
        this.popularites = popularites;
    }

    @GetMapping(MenusCycleController.CYCLE + "/popularites")
    @Operation(operationId = "popularitesCycle", summary = "Popularité prévue des mets de chaque repas composé du cycle, expliquée (VF-17)")
    @ApiResponse(responseCode = "200", description = "Repas offrant au moins un mets typé : date du prochain service, mets et facteurs")
    @ApiResponse(responseCode = "404", description = "Cycle inconnu, d'un autre tenant ou hors de la portée de lecture",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "Cycle ou historique trop vaste pour une estimation (500 repas, bornes de l'historique)",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public PopularitesCycleReponse popularitesCycle(@PathVariable UUID id,
                                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                                                    LocalDate date) {
        return popularites.traiter(new PopularitesCycleRequete(contexte.locataireId(), new CycleId(id), Optional.ofNullable(date)))
                .map(PopulariteCycleMappeur::popularites).orElseThrow(CycleIntrouvable::new);
    }
}
