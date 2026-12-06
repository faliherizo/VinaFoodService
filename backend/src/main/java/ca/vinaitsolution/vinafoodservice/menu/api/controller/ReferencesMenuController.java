package ca.vinaitsolution.vinafoodservice.menu.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.ReferencesMenuReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.StrategieReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.mappeur.CompositionMenuMappeur;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.ReferencesMenuRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ListerStrategiesGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ReferencesMenuGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Référentiels de la composition des menus (VF-08, CA-1, CA-4) : données du tenant et stratégies du logiciel. */
@RestController
public class ReferencesMenuController {

    static final String MENU = "/api/v1/menu";

    private final ContexteLocataire contexte;
    private final ReferencesMenuGestionnaire references;
    private final ListerStrategiesGestionnaire strategies;

    public ReferencesMenuController(ContexteLocataire contexte, ReferencesMenuGestionnaire references,
                                    ListerStrategiesGestionnaire strategies) {
        this.contexte = contexte;
        this.references = references;
        this.strategies = strategies;
    }

    @GetMapping(MENU + "/references")
    @ReferentielBorne
    @Operation(operationId = "lireReferencesMenu", summary = "Types de repas, familles d'aliments et types de plat du tenant")
    public ReferencesMenuReponse lireReferences() {
        return CompositionMenuMappeur.references(references.traiter(new ReferencesMenuRequete(contexte.locataireId())));
    }

    @GetMapping(MENU + "/strategies")
    @ReferentielBorne
    @Operation(operationId = "listerStrategiesComposition", summary = "Stratégies de composition offertes et leurs paramètres")
    public List<StrategieReponse> listerStrategies() {
        return strategies.traiter().stream().map(CompositionMenuMappeur::strategie).toList();
    }
}
