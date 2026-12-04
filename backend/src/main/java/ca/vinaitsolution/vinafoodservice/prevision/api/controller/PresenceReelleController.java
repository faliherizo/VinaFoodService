package ca.vinaitsolution.vinafoodservice.prevision.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.prevision.api.dto.PresenceReelleDemande;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.EnregistrerPresenceReelleCommande;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.gestionnaire.EnregistrerPresenceReelleGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/** Présences réelles des repas, saisies par le chef (VF-16, CA-1). */
@RestController
@RequestMapping(PresenceReelleController.CHEMIN)
public class PresenceReelleController {

    static final String CHEMIN = "/api/v1/prevision/presences-reelles";
    /** Type des réponses d'erreur (RFC 9457). */
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final EnregistrerPresenceReelleGestionnaire saisie;

    public PresenceReelleController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                    EnregistrerPresenceReelleGestionnaire saisie) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.saisie = saisie;
    }

    @PutMapping
    @Operation(operationId = "enregistrerPresenceReelle", summary = "Présence réelle d'un repas ; corrige la saisie précédente (VF-16)")
    @ApiResponse(responseCode = "204", description = "Présence enregistrée")
    @ApiResponse(responseCode = "400", description = "Saisie invalide, nommée par champ ; site inconnu, fermé ou hors portée", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> enregistrerPresenceReelle(@RequestBody PresenceReelleDemande demande) {
        saisie.traiter(new EnregistrerPresenceReelleCommande(contexte.locataireId(),
                new EnregistrerPresenceReelleCommande.Saisie(Optional.ofNullable(demande.siteId()), Optional.ofNullable(demande.jour()),
                        Optional.ofNullable(demande.typeRepasId()), demande.nombre()), utilisateur.acteur()));
        return ResponseEntity.noContent().build();
    }
}
