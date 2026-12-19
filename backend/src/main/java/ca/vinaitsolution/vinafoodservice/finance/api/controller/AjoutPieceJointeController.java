package ca.vinaitsolution.vinafoodservice.finance.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.JoindrePieceCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.JoindrePieceGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ContenuPieceJointe;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.util.UUID;

/**
 * Ajout d'une pièce jointe à une demande de crédit ou de charge (VF-41, EF-43 ; ADR 0169) : corps brut PDF, JPEG ou PNG, au plus
 * 5 Mio ; au-delà, seul un octet de plus est lu pour refuser. Le format et le contenu sont jugés par les octets, jamais par l'en-tête.
 */
@RestController
public class AjoutPieceJointeController {

    static final int OCTETS_LUS = ContenuPieceJointe.TAILLE_MAXIMALE + 1;
    private static final String PIECES = PiecesJointesDemandeController.PIECES;
    private static final String PROBLEME = "application/problem+json";
    private static final String PDF = "application/pdf";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final JoindrePieceGestionnaire ajout;

    public AjoutPieceJointeController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, JoindrePieceGestionnaire ajout) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.ajout = ajout;
    }

    @PostMapping(path = PIECES, consumes = {PDF, MediaType.IMAGE_JPEG_VALUE, MediaType.IMAGE_PNG_VALUE})
    @Operation(operationId = "joindrePieceDemande", summary = "Joint une pièce (PDF, JPEG ou PNG, au plus 5 Mio) à une demande ; au plus cinq par demande")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, description = "Binaire brut du fichier, au plus 5 Mio",
            content = {@Content(mediaType = PDF, schema = @Schema(type = "string", format = "binary")),
                    @Content(mediaType = MediaType.IMAGE_JPEG_VALUE, schema = @Schema(type = "string", format = "binary")),
                    @Content(mediaType = MediaType.IMAGE_PNG_VALUE, schema = @Schema(type = "string", format = "binary"))})
    @ApiResponse(responseCode = "201", description = "Pièce jointe ; son adresse en Location")
    @ApiResponse(responseCode = "400", description = "Nom, taille, format ou contenu actif refusé", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Demande absente du tenant ou hors portée", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Demande refusée ou réglée, ou plafond de cinq pièces atteint", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> joindrePieceDemande(@PathVariable UUID id, @RequestParam String nom, InputStream corps) throws IOException {
        UUID piece = ajout.traiter(new JoindrePieceCommande(contexte.locataireId(), id, nom, corps.readNBytes(OCTETS_LUS),
                utilisateur.acteur()));
        return ResponseEntity.created(URI.create(PIECES.replace("{id}", id.toString()) + "/" + piece)).build();
    }
}
