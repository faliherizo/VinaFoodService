package ca.vinaitsolution.vinafoodservice.menu.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.DecisionEnregistreeReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.DecisionRecommandationDemande;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.RecommandationsReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.mappeur.RecommandationMappeur;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.DeciderRecommandationCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.DeciderRecommandationGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.RecommanderRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.RecommanderGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.DecisionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleIntrouvable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/**
 * Recommandations de menus d'un cycle, expliquées, et décision d'une personne (VF-19 ; EF-26, EF-48, EF-49 ; ADR 0104, 0143) : la
 * lecture calcule, rien n'est écrit ; la décision recalcule la proposition sur la version lue du cycle.
 */
@RestController
public class RecommandationsCycleController {

    private static final String PROBLEME = "application/problem+json";
    static final String RECOMMANDATIONS = MenusCycleController.CYCLE + "/recommandations";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final RecommanderGestionnaire recommandations;
    private final DeciderRecommandationGestionnaire decision;

    public RecommandationsCycleController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                          RecommanderGestionnaire recommandations, DeciderRecommandationGestionnaire decision) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.recommandations = recommandations;
        this.decision = decision;
    }

    @GetMapping(RECOMMANDATIONS)
    @Operation(operationId = "recommandationsCycle", summary = "Propositions expliquées d'une stratégie pour le cycle, sur un horizon (VF-19)")
    @ApiResponse(responseCode = "200", description = "Propositions, surplus sans réemploi et facteurs ; ETag : version du cycle")
    @ApiResponse(responseCode = "400", description = "Stratégie inconnue ou horizon hors de 1 à 28 jours",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Cycle inconnu, d'un autre tenant ou hors de la portée de lecture",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "Lecture au-delà des bornes (500 mets, 25 types de plat, historique de la production)",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<RecommandationsReponse> recommandationsCycle(@PathVariable UUID id,
                                                                       @RequestParam(required = false) String strategie,
                                                                       @RequestParam(required = false)
                                                                       @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                                                       @RequestParam(required = false) Integer horizonJours) {
        RecommandationsReponse reponse = recommandations.traiter(new RecommanderRequete(contexte.locataireId(), new CycleId(id),
                        Optional.ofNullable(strategie), new RecommanderRequete.Periode(Optional.ofNullable(date),
                        Optional.ofNullable(horizonJours))))
                .map(RecommandationMappeur::recommandations).orElseThrow(CycleIntrouvable::new);
        return ResponseEntity.ok().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(reponse.version())))
                .body(reponse);
    }

    @PostMapping(RECOMMANDATIONS + "/decisions")
    @Operation(operationId = "deciderRecommandation",
            summary = "Accepter ou refuser (motif exigé) une proposition, sur la version lue du cycle ; la décision est enregistrée")
    @ApiResponse(responseCode = "201", description = "Décision enregistrée ; ETag : version du cycle qui en résulte")
    @ApiResponse(responseCode = "409", description = "Proposition périmée, cycle non modifiable ou version dépassée",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<DecisionEnregistreeReponse> deciderRecommandation(@PathVariable UUID id,
                                                                           @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND,
                                                                                   required = true, description = MenusCycleController.VERSION_LUE)
                                                                           // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                                                           @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false)
                                                                           String siCorrespond,
                                                                           @RequestBody DecisionRecommandationDemande demande) {
        DecisionEnregistreeVue enregistree = decision.traiter(new DeciderRecommandationCommande(contexte.locataireId(), new CycleId(id),
                new DeciderRecommandationCommande.Choix(demande.strategie(), demande.cle(), demande.decision(),
                        Optional.ofNullable(demande.date()), Optional.ofNullable(demande.horizonJours())),
                Optional.ofNullable(demande.motif()), VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)), utilisateur.acteur()));
        return ResponseEntity.status(HttpStatus.CREATED)
                .header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(enregistree.version())))
                .body(new DecisionEnregistreeReponse(enregistree.id(), enregistree.version()));
    }
}
