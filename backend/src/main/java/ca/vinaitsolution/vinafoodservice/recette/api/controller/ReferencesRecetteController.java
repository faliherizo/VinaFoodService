package ca.vinaitsolution.vinafoodservice.recette.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.DenreeProposeeReponse;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.ReferencesRecetteReponse;
import ca.vinaitsolution.vinafoodservice.recette.api.mappeur.RecetteMappeur;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.LireReferencesRecetteRequete;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.RechercherDenreesRequete;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire.LireReferencesRecetteGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire.RechercherDenreesGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Listes de choix du bottin et denrées proposées pour un ingrédient (CA-15). */
@RestController
public class ReferencesRecetteController {

    private final ContexteLocataire contexte;
    private final LireReferencesRecetteGestionnaire references;
    private final RechercherDenreesGestionnaire denrees;

    public ReferencesRecetteController(ContexteLocataire contexte, LireReferencesRecetteGestionnaire references,
                                       RechercherDenreesGestionnaire denrees) {
        this.contexte = contexte;
        this.references = references;
        this.denrees = denrees;
    }

    @GetMapping(RecettesController.MODULE + "/references")
    @Operation(operationId = "lireReferencesRecette", summary = "Types de plat, modes de cuisson, ustensiles, unités et allergènes du tenant")
    public ReferencesRecetteReponse lireReferencesRecette() {
        return RecetteMappeur.references(references.traiter(new LireReferencesRecetteRequete(contexte.locataireId())));
    }

    @GetMapping(RecettesController.MODULE + "/denrees")
    @Operation(operationId = "rechercherDenreesRecette",
            summary = "Au plus 20 denrées actives dont le nom ou le code contient le texte, avec leurs unités convertibles")
    public List<DenreeProposeeReponse> rechercherDenreesRecette(@RequestParam(required = false) String recherche) {
        return RecetteMappeur.denrees(denrees.traiter(new RechercherDenreesRequete(contexte.locataireId(), recherche)));
    }
}
