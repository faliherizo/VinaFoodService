package ca.vinaitsolution.vinafoodservice.pilotage.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.AnomaliesDemande;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.AnomaliesReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.TraitementAnomalieDemande;
import ca.vinaitsolution.vinafoodservice.pilotage.api.mappeur.AlertesMappeur;
import ca.vinaitsolution.vinafoodservice.pilotage.api.mappeur.AnomaliesMappeur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.TraiterAnomalieCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.TraiterAnomalieGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.AnomaliesRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.AnomaliesGestionnaire;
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
 * Anomalies de saisie (VF-31, EF-63) : détectées à la lecture sur les sites que l'utilisateur lit, chaque détecteur exigeant la
 * lecture de sa source ; traitement d'une anomalie (prise en charge, justifiée ou exclue, avec un motif pour ces deux dernières).
 */
@RestController
public class AnomaliesPilotageController {

    static final String ANOMALIES = "/api/v1/pilotage/anomalies";
    /** Type des réponses d'erreur (RFC 9457). */
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final AnomaliesGestionnaire lecture;
    private final TraiterAnomalieGestionnaire traitement;

    public AnomaliesPilotageController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, AnomaliesGestionnaire lecture,
                                       TraiterAnomalieGestionnaire traitement) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.traitement = traitement;
    }

    @GetMapping(ANOMALIES)
    @LectureComposeeBornee(borne = "≤ 200 sites ; ≤ 31 jours examinés ; détecteurs sous les bornes de chaque port ; une page de ≤ 100 anomalies")
    @Operation(operationId = "listerAnomaliesPilotage", summary = "Anomalies de saisie lisibles, filtrées et paginées, de la plus grave à la moins grave (EF-63)")
    @ApiResponse(responseCode = "400", description = "Type, état, premier jour ou pagination invalide", content = @Content(
            mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Site sans anomalie lisible, inconnu ou d'un autre tenant", content = @Content(
            mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public AnomaliesReponse lister(@ParameterObject @ModelAttribute AnomaliesDemande demande) {
        return AnomaliesMappeur.reponse(lecture.traiter(new AnomaliesRequete(contexte.locataireId(), new AnomaliesRequete.Filtres(
                Optional.ofNullable(demande.siteId()), Optional.ofNullable(demande.type()), Optional.ofNullable(demande.etat()),
                Optional.ofNullable(demande.depuis())), AlertesMappeur.pagination(demande.page(), demande.taille()))));
    }

    @PostMapping(ANOMALIES + "/traitements")
    @Operation(operationId = "traiterAnomaliePilotage", summary = "Prend en charge, justifie ou exclut une anomalie lisible (EF-63)")
    @ApiResponse(responseCode = "204", description = "Traitement enregistré (ajout seul)")
    @ApiResponse(responseCode = "400", description = "Clé, site ou décision absent, décision invalide, motif absent ou trop long",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Aucune anomalie lisible et traitable de cette clé à ce site", content = @Content(
            mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> traiter(@RequestBody TraitementAnomalieDemande demande) {
        traitement.traiter(new TraiterAnomalieCommande(contexte.locataireId(), new TraiterAnomalieCommande.Traitement(
                Optional.ofNullable(demande.cle()), Optional.ofNullable(demande.siteId()), Optional.ofNullable(demande.decision()),
                Optional.ofNullable(demande.motif())), utilisateur.acteur()));
        return ResponseEntity.noContent().build();
    }
}
