package ca.vinaitsolution.vinafoodservice.menu.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.ComparaisonScenariosReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.IdentifiantCreeReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.ScenarioAppliqueReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.ScenarioResumeReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.ScenarioSimulationDemande;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.SimulationDemande;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.SimulationReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.mappeur.SimulationMappeur;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.AppliquerScenarioCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.EnregistrerScenarioCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.AppliquerScenarioGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.EnregistrerScenarioGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.ComparerScenariosRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.LireScenarioRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.ListerScenariosRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.RecommanderRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.SimulerRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ComparerScenariosGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.LireScenarioGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ListerScenariosGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.SimulerGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ScenarioEnregistreVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ScenarioResumeVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleIntrouvable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ScenarioId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Simulation de scénarios de menus et de production d'un cycle (VF-20, EF-28, EF-64 ; ADR 0104, 0151) : simuler ne modifie aucune
 * donnée réelle ; un scénario s'enregistre, se relit recalculé, se compare (2 ou 3) et ses remplacements de mets s'appliquent au
 * cycle par sa commande de composition, sur la version lue.
 */
@RestController
public class SimulationsCycleController {

    private static final String PROBLEME = "application/problem+json";
    static final String SIMULATIONS = MenusCycleController.CYCLE + "/simulations";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final Requetes requetes;
    private final Commandes commandes;

    /** Gestionnaires des lectures (composant, l'assemblage du module ne connaissant pas l'API). */
    @Component
    public record Requetes(SimulerGestionnaire simuler, ListerScenariosGestionnaire lister, LireScenarioGestionnaire lire,
                           ComparerScenariosGestionnaire comparer) {
    }

    /** Gestionnaires des écritures (composant, l'assemblage du module ne connaissant pas l'API). */
    @Component
    public record Commandes(EnregistrerScenarioGestionnaire enregistrer, AppliquerScenarioGestionnaire appliquer) {
    }

    public SimulationsCycleController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, Requetes requetes, Commandes commandes) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.requetes = requetes;
        this.commandes = commandes;
    }

    @PostMapping(SIMULATIONS + "/calcul")
    @Operation(operationId = "simulerScenario", summary = "Simuler un scénario sur le cycle, sans rien écrire (VF-20, EF-28)")
    @ApiResponse(responseCode = "200", description = "Référence, scénario, écarts et effet de chaque variation ; ETag : version du cycle")
    @ApiResponse(responseCode = "400", description = "Période ou variation invalide, mets proposé inconnu, prix sans permission de lire les coûts",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Cycle inconnu, d'un autre tenant ou hors de la portée de lecture",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "Lecture au-delà des bornes (500 mets, production observée)",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<SimulationReponse> simulerScenario(@PathVariable UUID id, @RequestBody SimulationDemande demande) {
        SimulationReponse reponse = requetes.simuler().traiter(new SimulerRequete(contexte.locataireId(), new CycleId(id),
                        new RecommanderRequete.Periode(Optional.ofNullable(demande.date()), Optional.ofNullable(demande.horizonJours())),
                        SimulationMappeur.saisies(demande.variations())))
                .map(SimulationMappeur::simulation).orElseThrow(CycleIntrouvable::new);
        return avecVersion(reponse);
    }

    @PostMapping(SIMULATIONS)
    @Operation(operationId = "enregistrerScenario", summary = "Enregistrer un scénario de simulation du cycle (VF-20)")
    @ApiResponse(responseCode = "201", description = "Scénario enregistré ; ses résultats se recalculent à la lecture")
    @ApiResponse(responseCode = "400", description = "Nom, période ou variation invalide",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Plafond de 50 scénarios du cycle atteint",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<IdentifiantCreeReponse> enregistrerScenario(@PathVariable UUID id,
                                                                      @RequestBody ScenarioSimulationDemande demande) {
        ScenarioEnregistreVue enregistre = commandes.enregistrer().traiter(new EnregistrerScenarioCommande(contexte.locataireId(),
                new CycleId(id), new EnregistrerScenarioCommande.Saisie(demande.nom(), new RecommanderRequete.Periode(
                Optional.ofNullable(demande.date()), Optional.ofNullable(demande.horizonJours())),
                SimulationMappeur.saisies(demande.variations())), utilisateur.acteur()));
        return ResponseEntity.status(HttpStatus.CREATED).body(new IdentifiantCreeReponse(enregistre.id()));
    }

    @GetMapping(SIMULATIONS)
    @Operation(operationId = "scenariosSimulation", summary = "Scénarios enregistrés du cycle, paginés, du plus récent au plus ancien")
    @ApiResponse(responseCode = "404", description = "Cycle inconnu, d'un autre tenant ou hors de la portée de lecture")
    public PageReponse<ScenarioResumeReponse> scenariosSimulation(@PathVariable UUID id, @RequestParam(defaultValue = "1") int page,
                                                                  @RequestParam(defaultValue = "" + Pagination.TAILLE_PAR_DEFAUT)
                                                                  int taille) {
        Page<ScenarioResumeVue> lue = requetes.lister().traiter(new ListerScenariosRequete(contexte.locataireId(), new CycleId(id),
                new Pagination(page, taille))).orElseThrow(CycleIntrouvable::new);
        return new PageReponse<>(lue.elements().stream().map(SimulationMappeur::resume).toList(), lue.page(), lue.taille(),
                lue.total(), lue.totalPages());
    }

    @GetMapping(SIMULATIONS + "/comparaison")
    @Operation(operationId = "comparerScenarios", summary = "Comparer côte à côte 2 ou 3 scénarios enregistrés, recalculés (VF-20)")
    @ApiResponse(responseCode = "400", description = "Moins de 2 ou plus de 3 scénarios distincts, ou périodes différentes",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Cycle ou scénario inconnu, d'un autre tenant ou hors de la portée de lecture",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ComparaisonScenariosReponse comparerScenarios(@PathVariable UUID id, @RequestParam List<UUID> ids) {
        return requetes.comparer().traiter(new ComparerScenariosRequete(contexte.locataireId(), new CycleId(id),
                ids.stream().map(ScenarioId::new).toList())).map(SimulationMappeur::comparaison).orElseThrow(CycleIntrouvable::new);
    }

    @GetMapping(SIMULATIONS + "/{scenarioId}")
    @Operation(operationId = "scenarioSimulation", summary = "Un scénario enregistré, recalculé sur les données du moment (VF-20)")
    @ApiResponse(responseCode = "200", description = "La simulation du scénario, avec l'instant du calcul ; ETag : version du cycle")
    @ApiResponse(responseCode = "404", description = "Cycle ou scénario inconnu, d'un autre tenant ou hors de la portée de lecture",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<SimulationReponse> scenarioSimulation(@PathVariable UUID id, @PathVariable UUID scenarioId) {
        SimulationReponse reponse = requetes.lire().traiter(new LireScenarioRequete(contexte.locataireId(), new CycleId(id),
                new ScenarioId(scenarioId))).map(SimulationMappeur::simulation).orElseThrow(CycleIntrouvable::new);
        return avecVersion(reponse);
    }

    @PostMapping(SIMULATIONS + "/{scenarioId}/application")
    @Operation(operationId = "appliquerScenario",
            summary = "Appliquer au cycle les remplacements de mets d'un scénario, par la commande de composition, sur la version lue")
    @ApiResponse(responseCode = "200", description = "Remplacements appliqués ; ETag : version du cycle qui en résulte")
    @ApiResponse(responseCode = "409", description = "Cycle non modifiable, version dépassée, aucun changement ou violation bloquante de plus",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "428", description = "En-tête If-Match absent",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<ScenarioAppliqueReponse> appliquerScenario(@PathVariable UUID id, @PathVariable UUID scenarioId,
                                                                     @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND,
                                                                             required = true, description = MenusCycleController.VERSION_LUE)
                                                                     // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                                                     @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false)
                                                                     String siCorrespond) {
        VersionEnregistreeVue version = commandes.appliquer().traiter(new AppliquerScenarioCommande(contexte.locataireId(),
                new CycleId(id), new ScenarioId(scenarioId), VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)),
                utilisateur.acteur()));
        return ResponseEntity.ok().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(version.version())))
                .body(new ScenarioAppliqueReponse(version.version()));
    }

    private static ResponseEntity<SimulationReponse> avecVersion(SimulationReponse reponse) {
        return ResponseEntity.ok().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(reponse.version())))
                .body(reponse);
    }
}
