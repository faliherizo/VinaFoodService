package ca.vinaitsolution.vinafoodservice.finance.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.PrevisionnelHebdomadaireDemande;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.PrevisionnelHebdomadaireReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.PrevisionnelSaisiDemande;
import ca.vinaitsolution.vinafoodservice.finance.api.mappeur.BudgetsApiMappeur;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.SaisirPrevisionnelCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.SaisirPrevisionnelGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.PrevisionnelHebdomadaireRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.PrevisionnelHebdomadaireGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

/**
 * Prévisionnel hebdomadaire du prestataire (VF-22, EF-53) : coût prévu de chaque semaine, calculé à partir des présences prévues, des
 * menus approuvés et des coûts de revient publiés, ou saisi par le gérant prestataire pour un site de sa portée.
 */
@RestController
public class PrevisionnelBudgetsController {

    private static final String PROBLEME = "application/problem+json";
    private static final String PREVISIONNEL = BudgetsController.CHEMIN + "/previsionnel";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final PrevisionnelHebdomadaireGestionnaire lecture;
    private final SaisirPrevisionnelGestionnaire saisie;

    public PrevisionnelBudgetsController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                         PrevisionnelHebdomadaireGestionnaire lecture, SaisirPrevisionnelGestionnaire saisie) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.saisie = saisie;
    }

    @GetMapping(PREVISIONNEL)
    @Operation(operationId = "lirePrevisionnelHebdomadaire", summary = "Prévisionnel et réalisé des six semaines finissant à la semaine demandée")
    @ApiResponse(responseCode = "200", description = "Semaines, montants et facteurs du calcul")
    @ApiResponse(responseCode = "400", description = "Semaine invalide", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Site hors portée", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "Plus de vingt sites dans la portée : filtrer un site", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public PrevisionnelHebdomadaireReponse lirePrevisionnelHebdomadaire(@ParameterObject @ModelAttribute PrevisionnelHebdomadaireDemande demande) {
        return BudgetsApiMappeur.previsionnel(lecture.traiter(new PrevisionnelHebdomadaireRequete(contexte.locataireId(),
                Optional.ofNullable(demande.semaine()), Optional.ofNullable(demande.siteId()))));
    }

    @PutMapping(PREVISIONNEL + "/{siteId}/{semaine}")
    @Operation(operationId = "saisirPrevisionnelHebdomadaire", summary = "Saisit le prévisionnel d'une semaine pour un site ; il remplace le calculé")
    @ApiResponse(responseCode = "204", description = "Prévisionnel inscrit ; la saisie la plus récente fait foi ; celle d'un prestataire porte son prestataire et ne vaut que pour lui")
    @ApiResponse(responseCode = "400", description = "Montant ou semaine invalide", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Site hors portée, ou semaine où le prestataire rattaché ne dessert pas le site", content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> saisirPrevisionnelHebdomadaire(@PathVariable UUID siteId, @PathVariable String semaine,
                                                               @RequestBody PrevisionnelSaisiDemande demande) {
        saisie.traiter(new SaisirPrevisionnelCommande(contexte.locataireId(), siteId, semaine, Optional.ofNullable(demande.montant()),
                utilisateur.acteur()));
        return ResponseEntity.noContent().build();
    }
}
