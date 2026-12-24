package ca.vinaitsolution.vinafoodservice.menu.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.GabaritMetsReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.mappeur.CoutMenuMappeur;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.VariantesMetsRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.VariantesMetsGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Variantes servables des mets d'un repas (VF-89, EF-02) : gabarits de la version active et leurs composantes substituables. */
@RestController
public class VariantesMetsController {

    static final String VARIANTES = MetsMenuController.METS + "/variantes";

    private final ContexteLocataire contexte;
    private final VariantesMetsGestionnaire variantes;

    public VariantesMetsController(ContexteLocataire contexte, VariantesMetsGestionnaire variantes) {
        this.contexte = contexte;
        this.variantes = variantes;
    }

    @GetMapping(VARIANTES)
    @Operation(operationId = "variantesMetsMenu",
            summary = "Gabarits parmi 1 à 8 mets, avec leurs composantes substituables (ni quantité ni prix)")
    public List<GabaritMetsReponse> variantes(@RequestParam(name = "recetteId", required = false) List<UUID> recettes) {
        return variantes.traiter(new VariantesMetsRequete(contexte.locataireId(), Optional.ofNullable(recettes).orElse(List.of())))
                .stream().map(CoutMenuMappeur::gabarit).toList();
    }
}
