package ca.vinaitsolution.vinafoodservice.traiteur.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.RetirerAvisCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.gestionnaire.RetirerAvisGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DemandeId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Avis au résident par courriel (VF-43, ADR 0171) : le résident retire l'adresse donnée pour sa demande tant qu'elle n'est pas finale.
 * La demande d'une autre personne est inconnue (404, ADR 0101).
 */
@RestController
@RequestMapping(ReferencesTraiteurController.CHEMIN)
public class AvisCourrielTraiteurController {

    /** Type des réponses d'erreur (RFC 9457). */
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final RetirerAvisGestionnaire retrait;

    public AvisCourrielTraiteurController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, RetirerAvisGestionnaire retrait) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.retrait = retrait;
    }

    @DeleteMapping("/demandes/{id}/avis-courriel")
    @Operation(operationId = "retirerAvisCourrielTraiteur", summary = "Retire l'adresse où être avisé, tant que la demande n'est pas "
            + "finale (VF-43)")
    @ApiResponse(responseCode = "204", description = "Adresse retirée ; plus aucun avis n'est préparé pour cette demande")
    @ApiResponse(responseCode = "404", description = "Demande inconnue ou d'une autre personne", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Demande refusée, servie ou annulée (adresse déjà effacée), ou modifiée entre-temps",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> retirerAvisCourrielTraiteur(@PathVariable UUID id) {
        retrait.traiter(new RetirerAvisCommande(contexte.locataireId(), utilisateur.acteur(), new DemandeId(id)));
        return ResponseEntity.noContent().build();
    }
}
