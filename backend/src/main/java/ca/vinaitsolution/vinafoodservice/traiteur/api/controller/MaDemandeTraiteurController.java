package ca.vinaitsolution.vinafoodservice.traiteur.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.traiteur.api.dto.BesoinTraiteurDemande;
import ca.vinaitsolution.vinafoodservice.traiteur.api.mappeur.TraiteurApiMappeur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.AnnulerDemandeCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.ModifierDemandeCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.gestionnaire.AnnulerDemandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.gestionnaire.ModifierDemandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DemandeId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Demande du résident (VF-30, EF-57) : la modifier tant qu'elle est en examen, l'annuler. Celle d'une autre personne est inconnue
 * (404, ADR 0101).
 */
@RestController
@RequestMapping(ReferencesTraiteurController.CHEMIN)
public class MaDemandeTraiteurController {

    /** Type des réponses d'erreur (RFC 9457). */
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final ModifierDemandeGestionnaire modification;
    private final AnnulerDemandeGestionnaire annulation;

    public MaDemandeTraiteurController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                       ModifierDemandeGestionnaire modification, AnnulerDemandeGestionnaire annulation) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.modification = modification;
        this.annulation = annulation;
    }

    @PutMapping("/demandes/{id}")
    @Operation(operationId = "modifierDemandeTraiteur", summary = "Modifie sa demande en examen ou répond à une précision ; "
            + "l'adresse d'avis est remplacée ou retirée (VF-30, VF-43)")
    @ApiResponse(responseCode = "204", description = "Demande modifiée, de nouveau soumise")
    @ApiResponse(responseCode = "400", description = "Saisie invalide, nommée par champ", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Demande inconnue ou d'une autre personne", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Demande déjà décidée, ou modifiée entre-temps", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> modifierDemandeTraiteur(@PathVariable UUID id, @RequestBody BesoinTraiteurDemande demande) {
        modification.traiter(new ModifierDemandeCommande(contexte.locataireId(), utilisateur.acteur(), new DemandeId(id),
                TraiteurApiMappeur.besoin(demande), TraiteurApiMappeur.avis(demande)));
        return ResponseEntity.noContent().build();
    }


    @PostMapping("/demandes/{id}/annulation")
    @Operation(operationId = "annulerDemandeTraiteur", summary = "Annule sa demande ni refusée ni servie (VF-30)")
    @ApiResponse(responseCode = "204", description = "Demande annulée")
    @ApiResponse(responseCode = "404", description = "Demande inconnue ou d'une autre personne", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Demande refusée, servie ou déjà annulée", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> annulerDemandeTraiteur(@PathVariable UUID id) {
        annulation.traiter(new AnnulerDemandeCommande(contexte.locataireId(), utilisateur.acteur(), new DemandeId(id)));
        return ResponseEntity.noContent().build();
    }
}
