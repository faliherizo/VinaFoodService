package ca.vinaitsolution.vinafoodservice.integration.api.controller;

import ca.vinaitsolution.vinafoodservice.integration.api.dto.TypeRepriseReponse;
import ca.vinaitsolution.vinafoodservice.integration.api.mappeur.RepriseMappeur;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.LireGabaritRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerTypesRepriseRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.LireGabaritGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerTypesRepriseGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.TypeRepriseIntrouvable;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Types de données repris et leurs gabarits CSV (EF-59), en-tête dans la langue de la requête (fr-CA, en-CA). */
@RestController
public class GabaritsRepriseController {

    static final String REPRISES = "/api/v1/integration/reprises";

    private final ListerTypesRepriseGestionnaire types;
    private final LireGabaritGestionnaire gabarit;

    public GabaritsRepriseController(ListerTypesRepriseGestionnaire types, LireGabaritGestionnaire gabarit) {
        this.types = types;
        this.gabarit = gabarit;
    }

    @GetMapping(REPRISES + "/types")
    @Operation(operationId = "listerTypesReprise", summary = "Types de données repris (denrées, prix, recettes, inventaire "
            + "d'ouverture) et colonnes de leur gabarit (EF-59)")
    public List<TypeRepriseReponse> listerTypesReprise() {
        return types.traiter(new ListerTypesRepriseRequete()).stream().map(RepriseMappeur::type).toList();
    }

    @GetMapping(REPRISES + "/types/{type}/gabarit")
    @Operation(operationId = "telechargerGabaritReprise", summary = "Gabarit CSV d'un type de données (en-tête seul, sans formule) "
            + "dans la langue de la requête (EF-59)")
    public ResponseEntity<byte[]> telechargerGabaritReprise(@PathVariable String type) {
        return RepriseMappeur.fichier(gabarit.traiter(new LireGabaritRequete(type, RepriseMappeur.langue(LocaleContextHolder.getLocale())))
                .orElseThrow(TypeRepriseIntrouvable::new));
    }
}
