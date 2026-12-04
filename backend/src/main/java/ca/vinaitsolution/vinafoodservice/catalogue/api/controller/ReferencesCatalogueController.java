package ca.vinaitsolution.vinafoodservice.catalogue.api.controller;

import ca.vinaitsolution.vinafoodservice.catalogue.api.dto.ReferencesReponse;
import ca.vinaitsolution.vinafoodservice.catalogue.api.mappeur.DenreeMappeur;
import ca.vinaitsolution.vinafoodservice.catalogue.application.requete.LireReferencesRequete;
import ca.vinaitsolution.vinafoodservice.catalogue.application.requete.gestionnaire.LireReferencesGestionnaire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Listes de choix du catalogue : catégories, unités, allergènes désignés par le tenant (ADR 0005) et ses fournisseurs. */
@RestController
public class ReferencesCatalogueController {

    static final String CHEMIN = DenreesController.CATALOGUE + "/references";

    private final ContexteLocataire contexte;
    private final LireReferencesGestionnaire lecture;

    public ReferencesCatalogueController(ContexteLocataire contexte, LireReferencesGestionnaire lecture) {
        this.contexte = contexte;
        this.lecture = lecture;
    }

    @GetMapping(CHEMIN)
    @Operation(operationId = "lireReferencesCatalogue", summary = "Catégories, unités, allergènes et fournisseurs proposés (EF-29)")
    public ReferencesReponse lireReferencesCatalogue() {
        return DenreeMappeur.references(lecture.traiter(new LireReferencesRequete(contexte.locataireId())));
    }
}
