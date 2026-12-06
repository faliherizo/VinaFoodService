package ca.vinaitsolution.vinafoodservice.pilotage.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.AccuseAlerteDemande;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.AlertesDemande;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.AlertesReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.api.mappeur.AlertesMappeur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.AccuserAlerteCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.AccuserAlerteGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.AlertesRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.AlertesGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/**
 * Alertes métier (VF-14, EF-47) : calculées à la lecture pour les sites et les types que l'utilisateur lit ; accusé d'une alerte
 * (vue, ou traitée avec un motif). Toute session du tenant : chaque type exige les permissions de lecture de sa source, site par site.
 */
@RestController
public class AlertesPilotageController {

    static final String ALERTES = "/api/v1/pilotage/alertes";
    /** Type des réponses d'erreur (RFC 9457). */
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final AlertesGestionnaire lecture;
    private final AccuserAlerteGestionnaire accuse;

    public AlertesPilotageController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, AlertesGestionnaire lecture,
                                     AccuserAlerteGestionnaire accuse) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.accuse = accuse;
    }

    @GetMapping(ALERTES)
    @LectureComposeeBornee(borne = "≤ 200 sites ; alertes calculées sous les bornes de chaque source ; une page de ≤ 100 alertes")
    @Operation(operationId = "listerAlertesPilotage", summary = "Alertes métier lisibles, filtrées et paginées, de la plus grave à la moins grave (EF-47)")
    @ApiResponse(responseCode = "400", description = "Type, gravité, état ou pagination invalide", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Site sans alerte lisible, inconnu ou d'un autre tenant", content = @Content(
            mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public AlertesReponse lister(@ParameterObject @ModelAttribute AlertesDemande demande) {
        return AlertesMappeur.reponse(lecture.traiter(new AlertesRequete(contexte.locataireId(), new AlertesRequete.Filtres(
                Optional.ofNullable(demande.siteId()), Optional.ofNullable(demande.type()), Optional.ofNullable(demande.gravite()),
                Optional.ofNullable(demande.etat())), AlertesMappeur.pagination(demande.page(), demande.taille()))));
    }

    @PostMapping(ALERTES + "/accuses")
    @Operation(operationId = "accuserAlertePilotage", summary = "Accuse une alerte lisible : vue, ou traitée avec un motif (EF-47)")
    @ApiResponse(responseCode = "204", description = "Accusé enregistré (ajout seul)")
    @ApiResponse(responseCode = "400", description = "Clé, site ou état absent, état invalide, motif absent ou trop long",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Aucune alerte lisible de cette clé à ce site aujourd'hui", content = @Content(
            mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> accuser(@RequestBody AccuseAlerteDemande demande) {
        accuse.traiter(new AccuserAlerteCommande(contexte.locataireId(), new AccuserAlerteCommande.Accuse(
                Optional.ofNullable(demande.cle()), Optional.ofNullable(demande.siteId()), Optional.ofNullable(demande.etat()),
                Optional.ofNullable(demande.motif())), utilisateur.acteur()));
        return ResponseEntity.noContent().build();
    }
}
