package ca.vinaitsolution.vinafoodservice.traiteur.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.traiteur.api.dto.DecisionTraiteurDemande;
import ca.vinaitsolution.vinafoodservice.traiteur.api.mappeur.TraiteurApiMappeur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.DeciderDemandeCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.ServirDemandeCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.gestionnaire.DeciderDemandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.gestionnaire.ServirDemandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DemandeId;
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

import java.util.UUID;

/**
 * Examen d'une demande par le chef (VF-30, EF-57, BPMN P7) : accepter avec une proposition chiffrée, refuser avec un motif, demander
 * une précision ; puis déclarer servie la demande acceptée, ce qui la sort de l'inventaire du site (ADR 0145).
 */
@RestController
@RequestMapping(ReferencesTraiteurController.CHEMIN)
public class DecisionTraiteurController {

    /** Type des réponses d'erreur (RFC 9457). */
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final DeciderDemandeGestionnaire decision;
    private final ServirDemandeGestionnaire service;

    public DecisionTraiteurController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, DeciderDemandeGestionnaire decision,
                                      ServirDemandeGestionnaire service) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.decision = decision;
        this.service = service;
    }

    @PostMapping("/demandes/{id}/decisions")
    @Operation(operationId = "deciderDemandeTraiteur", summary = "Accepte, refuse ou demande une précision sur une demande (VF-30)")
    @ApiResponse(responseCode = "204", description = "Décision enregistrée au journal de la demande")
    @ApiResponse(responseCode = "400", description = "Décision, message ou proposition invalides, nommés par champ", content = @Content(
            mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Demande inconnue ou d'un site hors de la portée d'examen", content = @Content(
            mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "L'état de la demande n'admet pas la décision, ou elle a changé entre-temps",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> deciderDemandeTraiteur(@PathVariable UUID id, @RequestBody DecisionTraiteurDemande demande) {
        decision.traiter(new DeciderDemandeCommande(contexte.locataireId(), utilisateur.acteur(), new DemandeId(id),
                new DeciderDemandeCommande.Saisie(demande.decision(), demande.message(), TraiteurApiMappeur.articles(demande.proposition()))));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/demandes/{id}/service")
    @Operation(operationId = "servirDemandeTraiteur", summary = "Déclare servie une demande acceptée : sortie d'inventaire (VF-30, EF-57)")
    @ApiResponse(responseCode = "204", description = "Demande servie ; DemandeTraiteurServie publié pour l'inventaire")
    @ApiResponse(responseCode = "404", description = "Demande inconnue ou d'un site hors de la portée d'examen", content = @Content(
            mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Demande non acceptée ou déjà servie", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> servirDemandeTraiteur(@PathVariable UUID id) {
        service.traiter(new ServirDemandeCommande(contexte.locataireId(), utilisateur.acteur(), new DemandeId(id)));
        return ResponseEntity.noContent().build();
    }
}
