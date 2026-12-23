package ca.vinaitsolution.vinafoodservice.finance.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ExportDonnees;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.ControleHebdomadaireDemande;
import ca.vinaitsolution.vinafoodservice.finance.api.mappeur.FinanceApiMappeur;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ControlerSemaineRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ExporterControleRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ExporterControleGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ExportFinanceVue;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/** Export CSV du contrôle hebdomadaire des prix facturés (VF-41, EF-43) : même filtre, même portée et même borne que l'écran. */
@RestController
@RequestMapping(ControlePrixController.CHEMIN)
public class ExportControlePrixController {

    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ExporterControleGestionnaire export;

    public ExportControlePrixController(ContexteLocataire contexte, ExporterControleGestionnaire export) {
        this.contexte = contexte;
        this.export = export;
    }

    @GetMapping("/export.csv")
    @ExportDonnees("finance.controle-prix-csv")
    @Operation(operationId = "exporterControlePrixCsv", summary = "Toutes les lignes contrôlées de la semaine filtrée, avec leurs facteurs, "
            + "en CSV (sans formule) ; même filtre et même portée que l'écran, en-têtes dans la langue demandée (VF-41)")
    @ApiResponse(responseCode = "200", description = "Fichier CSV", content = @Content(mediaType = "text/csv",
            schema = @Schema(type = "string", format = "binary")))
    @ApiResponse(responseCode = "400", description = "Semaine manquante ou invalide", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "Plus de 300 factures dans la semaine filtrée", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<byte[]> exporterControlePrixCsv(@ParameterObject @ModelAttribute ControleHebdomadaireDemande demande) {
        ExportFinanceVue fichier = export.traiter(new ExporterControleRequete(contexte.locataireId(), Optional.ofNullable(demande.semaine()),
                new ControlerSemaineRequete.Filtre(Optional.ofNullable(demande.fournisseurId()), Optional.ofNullable(demande.siteId()),
                        Boolean.TRUE.equals(demande.ecartsSeulement())), FinanceApiMappeur.langue(LocaleContextHolder.getLocale())));
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(fichier.typeMedia()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(fichier.nomFichier()).build().toString())
                .body(fichier.contenu());
    }
}
