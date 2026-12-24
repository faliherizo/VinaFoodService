package ca.vinaitsolution.vinafoodservice.cout.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.cout.api.dto.CoutRecetteReponse;
import ca.vinaitsolution.vinafoodservice.cout.api.dto.CoutVarianteReponse;
import ca.vinaitsolution.vinafoodservice.cout.api.dto.CoutVersionDemande;
import ca.vinaitsolution.vinafoodservice.cout.api.dto.CoutsSelectionDemande;
import ca.vinaitsolution.vinafoodservice.cout.api.mappeur.CoutMappeur;
import ca.vinaitsolution.vinafoodservice.cout.application.requete.gestionnaire.CoutVarianteGestionnaire;
import ca.vinaitsolution.vinafoodservice.cout.application.requete.gestionnaire.CoutsSelectionGestionnaire;
import ca.vinaitsolution.vinafoodservice.cout.domaine.exception.RecetteCoutIntrouvable;
import io.swagger.v3.oas.annotations.Operation;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Coût dans le bottin et sur la fiche recette (VF-88, EF-02, EF-05, EF-08) : les recettes d'une page du bottin en une lecture groupée,
 * et une version de recette — variante d'un gabarit comprise — avec le coût de son lot. Un site hors de la portée rend 404.
 */
@RestController
public class CoutVariantesController {

    private final ContexteLocataire contexte;
    private final CoutsSelectionGestionnaire selection;
    private final CoutVarianteGestionnaire variante;

    public CoutVariantesController(ContexteLocataire contexte, CoutsSelectionGestionnaire selection, CoutVarianteGestionnaire variante) {
        this.contexte = contexte;
        this.selection = selection;
        this.variante = variante;
    }

    @GetMapping(CoutRecettesController.COUTS + "/recettes/selection")
    @Operation(operationId = "listerCoutsSelection",
            summary = "Coût de revient des recettes nommées (recetteId répétable, 1 à 100 : une page du bottin) au site et à la date ; "
                    + "une recette sans version active est absente (EF-08)")
    public List<CoutRecetteReponse> listerCoutsSelection(@ParameterObject @ModelAttribute CoutsSelectionDemande demande) {
        return selection.traiter(CoutMappeur.selection(contexte.locataireId(), demande)).stream().map(CoutMappeur::cout).toList();
    }

    @GetMapping(CoutRecettesController.COUTS + "/recettes/{recetteId}/versions/{numero}")
    @Operation(operationId = "lireCoutVersion",
            summary = "Coût d'une version de recette au site et à la date, et de son lot (portions) ; substitution=rang:denreeId "
                    + "(répétable) chiffre une variante d'un gabarit, comme la fiche et la valeur nutritive (EF-02, EF-05, EF-08)")
    public CoutVarianteReponse lireCoutVersion(@PathVariable UUID recetteId, @PathVariable int numero,
                                               @ParameterObject @ModelAttribute CoutVersionDemande demande) {
        return variante.traiter(CoutMappeur.variante(contexte.locataireId(), recetteId, numero, demande))
                .map(CoutMappeur::variante).orElseThrow(RecetteCoutIntrouvable::new);
    }
}
