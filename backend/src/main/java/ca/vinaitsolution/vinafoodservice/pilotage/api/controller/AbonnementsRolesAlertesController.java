package ca.vinaitsolution.vinafoodservice.pilotage.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.AbonnementAlertesDemande;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.AbonnementsRolesReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.api.mappeur.AbonnementsAlertesMappeur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.RemplacerAbonnementsRoleCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.RemplacerAbonnementsRoleGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.AbonnementsRolesRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.LireAbonnementsRolesGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Abonnements des rôles du tenant aux alertes métier (VF-50, ADR 0178) : {@code pilotage.alertes.configurer} sur tout le tenant. */
@RestController
public class AbonnementsRolesAlertesController {

    private static final String ROLES = MesAbonnementsAlertesController.ABONNEMENTS + "/roles";
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final LireAbonnementsRolesGestionnaire lecture;
    private final RemplacerAbonnementsRoleGestionnaire remplacement;

    public AbonnementsRolesAlertesController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                             LireAbonnementsRolesGestionnaire lecture, RemplacerAbonnementsRoleGestionnaire remplacement) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.remplacement = remplacement;
    }

    @GetMapping(ROLES)
    @Operation(operationId = "lireAbonnementsRolesAlertes", summary = "Rôles du tenant et leurs cibles d'abonnement aux alertes (EF-47)")
    public AbonnementsRolesReponse lire() {
        return AbonnementsAlertesMappeur.roles(lecture.traiter(new AbonnementsRolesRequete(contexte.locataireId())));
    }

    @PutMapping(ROLES + "/{roleId}")
    @Operation(operationId = "remplacerAbonnementsRoleAlertes", summary = "Remplace les cibles d'abonnement d'un rôle du tenant (EF-47)")
    @ApiResponse(responseCode = "204", description = "Abonnement du rôle remplacé, consigné au journal de configuration")
    @ApiResponse(responseCode = "400", description = "Type absent ou inconnu, doublon, plus de 50 cibles", content = @Content(
            mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Configuration des alertes limitée à des sites", content = @Content(
            mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Rôle ou site inconnu ou d'un autre tenant", content = @Content(
            mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> remplacer(@PathVariable UUID roleId, @RequestBody(required = false) AbonnementAlertesDemande demande) {
        remplacement.traiter(new RemplacerAbonnementsRoleCommande(contexte.locataireId(), roleId, AbonnementsAlertesMappeur.cibles(demande),
                utilisateur.acteur()));
        return ResponseEntity.noContent().build();
    }
}
