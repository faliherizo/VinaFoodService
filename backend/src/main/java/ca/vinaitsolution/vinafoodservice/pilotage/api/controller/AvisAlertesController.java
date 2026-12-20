package ca.vinaitsolution.vinafoodservice.pilotage.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.MesAvisReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.api.mappeur.AbonnementsAlertesMappeur;
import ca.vinaitsolution.vinafoodservice.pilotage.api.mappeur.AlertesMappeur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.MarquerAvisLuCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.MarquerAvisLuGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.MesAvisRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.MesAvisGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AvisAlerteId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Mes avis d'alertes dans l'application (VF-50, ADR 0178) : toute session du tenant, ses seuls avis. */
@RestController
public class AvisAlertesController {

    static final String AVIS = AlertesPilotageController.ALERTES + "/avis";
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final MesAvisGestionnaire lecture;
    private final MarquerAvisLuGestionnaire marquage;

    public AvisAlertesController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, MesAvisGestionnaire lecture,
                                 MarquerAvisLuGestionnaire marquage) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.marquage = marquage;
    }

    @GetMapping(AVIS)
    @Operation(operationId = "listerMesAvisAlertes", summary = "Mes avis d'alertes, du plus récent au plus ancien, et le nombre de non lus (EF-47)")
    @ApiResponse(responseCode = "400", description = "Pagination invalide", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public MesAvisReponse lister(@RequestParam(required = false) Integer page, @RequestParam(required = false) Integer taille) {
        return AbonnementsAlertesMappeur.avis(lecture.traiter(new MesAvisRequete(contexte.locataireId(), utilisateur.acteur(),
                AlertesMappeur.pagination(page, taille))));
    }

    @PostMapping(AVIS + "/{id}/lecture")
    @Operation(operationId = "marquerAvisAlerteLu", summary = "Marque lu l'un de mes avis d'alertes (EF-47)")
    @ApiResponse(responseCode = "204", description = "Avis lu")
    @ApiResponse(responseCode = "404", description = "Avis inconnu, d'une autre personne ou d'un autre tenant", content = @Content(
            mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> marquerLu(@PathVariable UUID id) {
        marquage.traiter(new MarquerAvisLuCommande(contexte.locataireId(), utilisateur.acteur(), new AvisAlerteId(id)));
        return ResponseEntity.noContent().build();
    }
}
