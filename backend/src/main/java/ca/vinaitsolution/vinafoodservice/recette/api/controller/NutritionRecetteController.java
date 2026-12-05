package ca.vinaitsolution.vinafoodservice.recette.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.NutritionVersionReponse;
import ca.vinaitsolution.vinafoodservice.recette.api.mappeur.NutritionRecetteMappeur;
import ca.vinaitsolution.vinafoodservice.recette.api.mappeur.SaisieRecetteMappeur;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.LireNutritionVersionRequete;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire.LireNutritionVersionGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.VersionIntrouvable;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Valeur nutritive par portion d'une version de recette (EF-30, EF-02 ; ADR 0118), variante comprise, calculée à la lecture.
 */
@RestController
public class NutritionRecetteController {

    private final ContexteLocataire contexte;
    private final LireNutritionVersionGestionnaire nutrition;

    public NutritionRecetteController(ContexteLocataire contexte, LireNutritionVersionGestionnaire nutrition) {
        this.contexte = contexte;
        this.nutrition = nutrition;
    }

    @GetMapping(RecettesController.RECETTE + "/versions/{numero}/nutrition")
    @Operation(operationId = "lireNutritionVersion",
            summary = "Valeur nutritive par portion d'une version, arrondie pour l'étiquette, avec le % de la valeur quotidienne ; "
                    + "substitution=rang:denreeId (répétable) la calcule sur une variante (EF-30, EF-02)")
    public NutritionVersionReponse lireNutritionVersion(@PathVariable UUID id, @PathVariable int numero,
                                                        @RequestParam(name = "substitution", required = false) List<String> substitutions) {
        return nutrition.traiter(new LireNutritionVersionRequete(contexte.locataireId(), new RecetteId(id), numero,
                        SaisieRecetteMappeur.substitutions(substitutions)))
                .map(NutritionRecetteMappeur::nutrition).orElseThrow(VersionIntrouvable::new);
    }
}
