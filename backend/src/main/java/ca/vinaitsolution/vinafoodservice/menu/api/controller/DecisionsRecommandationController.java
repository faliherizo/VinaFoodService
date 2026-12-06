package ca.vinaitsolution.vinafoodservice.menu.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.DecisionRecommandationReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.ReemploisReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.mappeur.RecommandationMappeur;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.ListerDecisionsRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.ReemploisSiteRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ListerDecisionsGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ReemploisSiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.DecisionRecommandationVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleIntrouvable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.UUID;

/** Décisions enregistrées sur les recommandations d'un cycle, et réemploi des surplus d'un site (VF-19 ; EF-48 ; ADR 0143). */
@RestController
public class DecisionsRecommandationController {

    /** Site hors de la portée de lecture des menus : 404, sans distinction d'un site inconnu. */
    static final String SITE_INTROUVABLE = "menu.site.introuvable";

    private final ContexteLocataire contexte;
    private final ListerDecisionsGestionnaire decisions;
    private final ReemploisSiteGestionnaire reemplois;

    public DecisionsRecommandationController(ContexteLocataire contexte, ListerDecisionsGestionnaire decisions,
                                             ReemploisSiteGestionnaire reemplois) {
        this.contexte = contexte;
        this.decisions = decisions;
        this.reemplois = reemplois;
    }

    @GetMapping(RecommandationsCycleController.RECOMMANDATIONS + "/decisions")
    @Operation(operationId = "decisionsRecommandation", summary = "Décisions enregistrées sur les recommandations du cycle, paginées")
    @ApiResponse(responseCode = "404", description = "Cycle inconnu, d'un autre tenant ou hors de la portée de lecture")
    public PageReponse<DecisionRecommandationReponse> decisionsRecommandation(@PathVariable UUID id,
                                                                            @RequestParam(defaultValue = "1") int page,
                                                                            @RequestParam(defaultValue = "" + Pagination.TAILLE_PAR_DEFAUT)
                                                                            int taille) {
        Page<DecisionRecommandationVue> lue = decisions.traiter(new ListerDecisionsRequete(contexte.locataireId(), new CycleId(id),
                new Pagination(page, taille))).orElseThrow(CycleIntrouvable::new);
        return new PageReponse<>(lue.elements().stream().map(RecommandationMappeur::decision).toList(), lue.page(), lue.taille(),
                lue.total(), lue.totalPages());
    }

    @GetMapping("/api/v1/menu/reemplois")
    @Operation(operationId = "reemploisSurplus", summary = "Réemploi des surplus utilisables d'un site un jour : décidé, proposé ou aucun (EF-48)")
    @ApiResponse(responseCode = "404", description = "Site hors de la portée de lecture des menus")
    public ReemploisReponse reemploisSurplus(@RequestParam UUID siteId,
                                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate jour) {
        return reemplois.traiter(new ReemploisSiteRequete(contexte.locataireId(), new SiteId(siteId), jour))
                .map(RecommandationMappeur::reemplois).orElseThrow(() -> new RessourceIntrouvable(SITE_INTROUVABLE));
    }
}
