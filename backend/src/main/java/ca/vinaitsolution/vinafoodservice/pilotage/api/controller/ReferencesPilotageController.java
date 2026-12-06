package ca.vinaitsolution.vinafoodservice.pilotage.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.ReferencesPilotageReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.api.mappeur.PilotageMappeur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.ReferencesPilotageRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.ReferencesPilotageGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Ce que l'utilisateur peut demander dans les rapports : ses sites lisibles et les axes ouverts (VF-24). */
@RestController
public class ReferencesPilotageController {

    private final ContexteLocataire contexte;
    private final ReferencesPilotageGestionnaire references;

    public ReferencesPilotageController(ContexteLocataire contexte, ReferencesPilotageGestionnaire references) {
        this.contexte = contexte;
        this.references = references;
    }

    @GetMapping("/api/v1/pilotage/references")
    @ReferentielBorne
    @Operation(operationId = "lireReferencesPilotage", summary = "Sites lisibles et axes de consolidation ouverts (EF-14)")
    public ReferencesPilotageReponse lire() {
        return PilotageMappeur.references(references.traiter(new ReferencesPilotageRequete(contexte.locataireId())));
    }
}
