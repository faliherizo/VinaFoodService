package ca.vinaitsolution.vinafoodservice.pilotage.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ExportDonnees;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.ExportAnomaliesDemande;
import ca.vinaitsolution.vinafoodservice.pilotage.api.mappeur.PilotageMappeur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.AnomaliesRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.ExporterAnomaliesRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.ExporterAnomaliesGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ExportVue;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/**
 * Export CSV des anomalies de saisie (VF-83, EF-63 ; hypothèse de travail sur Q-39) : mêmes filtres, même portée et même ordre que
 * la liste, toutes les pages ; chaque export réussi est consigné au journal des accès (ADR 0196).
 */
@RestController
public class ExportAnomaliesController {

    static final String EXPORT = AnomaliesPilotageController.ANOMALIES + "/export.csv";
    /** Type des réponses d'erreur (RFC 9457). */
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ExporterAnomaliesGestionnaire export;

    public ExportAnomaliesController(ContexteLocataire contexte, ExporterAnomaliesGestionnaire export) {
        this.contexte = contexte;
        this.export = export;
    }

    @GetMapping(EXPORT)
    @ExportDonnees("pilotage.anomalies-csv")
    @Operation(operationId = "exporterAnomaliesCsv", summary = "Toutes les anomalies de saisie lisibles et filtrées, avec leurs facteurs, en "
            + "CSV (sans formule) ; mêmes filtres et même portée que la liste, en-têtes dans la langue demandée (VF-83, EF-63)")
    @ApiResponse(responseCode = "200", description = "Fichier CSV", content = @Content(mediaType = "text/csv",
            schema = @Schema(type = "string", format = "binary")))
    @ApiResponse(responseCode = "400", description = "Type, état ou premier jour invalide", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Site sans anomalie lisible, inconnu ou d'un autre tenant", content = @Content(
            mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "Plus de 5 000 anomalies retenues", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<byte[]> exporterAnomaliesCsv(@ParameterObject @ModelAttribute ExportAnomaliesDemande demande) {
        ExportVue fichier = export.traiter(new ExporterAnomaliesRequete(contexte.locataireId(), new AnomaliesRequete.Filtres(
                Optional.ofNullable(demande.siteId()), Optional.ofNullable(demande.type()), Optional.ofNullable(demande.etat()),
                Optional.ofNullable(demande.depuis())), PilotageMappeur.langue(LocaleContextHolder.getLocale())));
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(fichier.typeMedia()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(fichier.nomFichier()).build().toString())
                .body(fichier.contenu());
    }
}
