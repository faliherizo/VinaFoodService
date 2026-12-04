package ca.vinaitsolution.vinafoodservice.prevision.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.prevision.api.dto.FacteurReponse;
import ca.vinaitsolution.vinafoodservice.prevision.api.dto.IdentifiantCreeReponse;
import ca.vinaitsolution.vinafoodservice.prevision.api.dto.NouveauFacteurDemande;
import ca.vinaitsolution.vinafoodservice.prevision.api.mappeur.PrevisionPresencesMappeur;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.DeclarerFacteurCommande;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.RetirerFacteurCommande;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.gestionnaire.DeclarerFacteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.gestionnaire.RetirerFacteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.ListerFacteursRequete;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.gestionnaire.ListerFacteursGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FacteurId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Facteurs de prévision d'un site : travaux et événements hors norme (VF-16). */
@RestController
@RequestMapping(FacteurPrevisionController.CHEMIN)
public class FacteurPrevisionController {

    static final String CHEMIN = "/api/v1/prevision/facteurs";
    /** Type des réponses d'erreur (RFC 9457). */
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final Gestionnaires gestionnaires;

    /** Cas d'utilisation servis par la ressource. */
    public record Gestionnaires(DeclarerFacteurGestionnaire declaration, RetirerFacteurGestionnaire retrait,
                                ListerFacteursGestionnaire liste) {
    }

    public FacteurPrevisionController(ContexteLocataire contexte, DeclarerFacteurGestionnaire declaration,
                                      RetirerFacteurGestionnaire retrait, ListerFacteursGestionnaire liste) {
        this.contexte = contexte;
        this.gestionnaires = new Gestionnaires(declaration, retrait, liste);
    }

    @GetMapping
    @LectureComposeeBornee(borne = "période ≤ 366 jours ; facteurs bornés à 1 000 par tenant")
    @Operation(operationId = "listerFacteurs", summary = "Facteurs d'un site qui chevauchent la période (VF-16)")
    @ApiResponse(responseCode = "200", description = "Facteurs triés par début ; au plus 1 000 par tenant")
    @ApiResponse(responseCode = "400", description = "Période invalide", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Site absent du tenant ou hors de la portée de lecture", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public List<FacteurReponse> listerFacteurs(@RequestParam UUID siteId, @RequestParam LocalDate du, @RequestParam LocalDate au) {
        return gestionnaires.liste().traiter(new ListerFacteursRequete(contexte.locataireId(), new SiteId(siteId), du, au)).stream()
                .map(PrevisionPresencesMappeur::facteur).toList();
    }

    @PostMapping
    @Operation(operationId = "declarerFacteur", summary = "Déclare des travaux ou un événement hors norme sur un site (VF-16)")
    @ApiResponse(responseCode = "201", description = "Facteur déclaré")
    @ApiResponse(responseCode = "400", description = "Saisie invalide, nommée par champ", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Plafond de facteurs du tenant atteint", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<IdentifiantCreeReponse> declarerFacteur(@RequestBody NouveauFacteurDemande demande) {
        FacteurId id = gestionnaires.declaration().traiter(new DeclarerFacteurCommande(contexte.locataireId(),
                new DeclarerFacteurCommande.Declaration(Optional.ofNullable(demande.siteId()),
                        new DeclarerFacteurCommande.Type(demande.nature(), Optional.ofNullable(demande.typeId())),
                        Optional.ofNullable(demande.du()), Optional.ofNullable(demande.au()), demande.effetPourcentage(),
                        demande.description())));
        return ResponseEntity.created(URI.create(CHEMIN + "/" + id.valeur())).body(new IdentifiantCreeReponse(id.valeur()));
    }

    @DeleteMapping("/{id}")
    @Operation(operationId = "retirerFacteur", summary = "Retire un facteur (VF-16)")
    @ApiResponse(responseCode = "204", description = "Facteur retiré")
    @ApiResponse(responseCode = "404", description = "Facteur absent du tenant ou d'un site hors portée", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> retirerFacteur(@PathVariable UUID id) {
        gestionnaires.retrait().traiter(new RetirerFacteurCommande(contexte.locataireId(), new FacteurId(id)));
        return ResponseEntity.noContent().build();
    }
}
