package ca.vinaitsolution.vinafoodservice.finance.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.PieceJointeReponse;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.LirePieceJointeRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ListerPiecesJointesRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.LirePieceJointeGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ListerPiecesJointesGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.FichierPieceJointeVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.PieceJointeVue;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/**
 * Pièces jointes d'une demande de crédit ou de charge (VF-41, EF-43 ; ADR 0169) : liste et téléchargement en pièce attachée, jamais
 * interprétée par le navigateur. L'ajout relève de {@link AjoutPieceJointeController}.
 */
@RestController
public class PiecesJointesDemandeController {

    static final String PIECES = "/api/v1/finance/demandes/{id}/pieces-jointes";
    private static final String PROBLEME = "application/problem+json";
    private static final String PDF = "application/pdf";

    private final ContexteLocataire contexte;
    private final ListerPiecesJointesGestionnaire liste;
    private final LirePieceJointeGestionnaire lecture;

    public PiecesJointesDemandeController(ContexteLocataire contexte, ListerPiecesJointesGestionnaire liste, LirePieceJointeGestionnaire lecture) {
        this.contexte = contexte;
        this.liste = liste;
        this.lecture = lecture;
    }

    @GetMapping(PIECES)
    @Operation(operationId = "listerPiecesJointesDemande", summary = "Pièces jointes d'une demande, de la plus ancienne à la plus récente (au plus cinq)")
    @ApiResponse(responseCode = "200", description = "Pièces jointes de la demande")
    @ApiResponse(responseCode = "404", description = "Demande absente du tenant ou hors portée", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public List<PieceJointeReponse> listerPiecesJointesDemande(@PathVariable UUID id) {
        return liste.traiter(new ListerPiecesJointesRequete(contexte.locataireId(), id)).stream()
                .map(PiecesJointesDemandeController::reponse).toList();
    }

    @GetMapping(PIECES + "/{pieceId}")
    @Operation(operationId = "telechargerPieceJointeDemande", summary = "Binaire d'une pièce jointe, en pièce attachée")
    @ApiResponse(responseCode = "200", description = "Binaire de la pièce, au type reconnu à l'ajout",
            content = {@Content(mediaType = PDF, schema = @Schema(type = "string", format = "binary")),
                    @Content(mediaType = MediaType.IMAGE_JPEG_VALUE, schema = @Schema(type = "string", format = "binary")),
                    @Content(mediaType = MediaType.IMAGE_PNG_VALUE, schema = @Schema(type = "string", format = "binary"))})
    @ApiResponse(responseCode = "404", description = "Demande ou pièce absente du tenant ou hors portée", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<byte[]> telechargerPieceJointeDemande(@PathVariable UUID id, @PathVariable UUID pieceId) {
        FichierPieceJointeVue fichier = lecture.traiter(new LirePieceJointeRequete(contexte.locataireId(), id, pieceId));
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(fichier.typeMedia()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(fichier.nom(), StandardCharsets.UTF_8)
                        .build().toString())
                .header("X-Content-Type-Options", "nosniff").body(fichier.contenu());
    }

    static PieceJointeReponse reponse(PieceJointeVue vue) {
        return new PieceJointeReponse(vue.id(), vue.nom(), vue.typeMedia(), vue.taille(), vue.empreinte(), vue.deposeePar(), vue.deposeeLe());
    }
}
