package ca.vinaitsolution.vinafoodservice.production.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.production.api.dto.CorrectionPerteDemande;
import ca.vinaitsolution.vinafoodservice.production.api.dto.IdentifiantCreeReponse;
import ca.vinaitsolution.vinafoodservice.production.application.commande.CorrigerPerteCommande;
import ca.vinaitsolution.vinafoodservice.production.application.commande.gestionnaire.CorrigerPerteGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.PerteId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.Optional;
import java.util.UUID;

/** Correction motivée d'une perte : une nouvelle écriture qui la remplace, jamais une modification (VF-13, EF-46, EF-63). */
@RestController
@RequestMapping(PerteController.CHEMIN)
public class CorrectionPerteController {

    /** Type des réponses d'erreur (RFC 9457). */
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final CorrigerPerteGestionnaire correction;

    public CorrectionPerteController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, CorrigerPerteGestionnaire correction) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.correction = correction;
    }

    @PostMapping("/{id}/corrections")
    @Operation(operationId = "corrigerPerte", summary = "Corrige une perte par une nouvelle écriture motivée (VF-13, EF-63)")
    @ApiResponse(responseCode = "201", description = "Correction inscrite ; elle remplace la perte dans le registre")
    @ApiResponse(responseCode = "400", description = "Saisie invalide, nommée par champ", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Perte absente du tenant ou d'un site hors portée", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Perte déjà corrigée : seule l'écriture en vigueur se corrige", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<IdentifiantCreeReponse> corrigerPerte(@PathVariable UUID id, @RequestBody CorrectionPerteDemande demande) {
        PerteId nouvelle = correction.traiter(new CorrigerPerteCommande(contexte.locataireId(), new PerteId(id),
                new CorrigerPerteCommande.Rectification(demande.quantite(), Optional.ofNullable(demande.categorieId()),
                        Optional.ofNullable(demande.causeId()), demande.motif()),
                Boolean.TRUE.equals(demande.confirmerDepassement()), utilisateur.acteur()));
        return ResponseEntity.created(URI.create(PerteController.CHEMIN + "/" + nouvelle.valeur())).body(new IdentifiantCreeReponse(nouvelle.valeur()));
    }
}
