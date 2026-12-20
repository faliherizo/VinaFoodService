package ca.vinaitsolution.vinafoodservice.referentiel.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.referentiel.api.dto.ResolutionCodeReponse;
import ca.vinaitsolution.vinafoodservice.referentiel.api.mappeur.CatalogueMappeur;
import ca.vinaitsolution.vinafoodservice.referentiel.application.requete.ResoudreCodeRequete;
import ca.vinaitsolution.vinafoodservice.referentiel.application.requete.gestionnaire.ResoudreCodeGestionnaire;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Traduction d'un code source en valeur du tenant (MT-04, CA-4) ; « sans correspondance » est une réponse 200, pas une erreur.
 * Le code source est un code de nomenclature (jamais un identifiant de personne) : il peut figurer dans l'URL.
 */
@RestController
public class ResolutionCodeController {

    static final String CHEMIN = "/api/v1/referentiels/resolutions";

    private final ContexteLocataire contexte;
    private final ResoudreCodeGestionnaire resolution;

    public ResolutionCodeController(ContexteLocataire contexte, ResoudreCodeGestionnaire resolution) {
        this.contexte = contexte;
        this.resolution = resolution;
    }

    @GetMapping(CHEMIN)
    public ResolutionCodeReponse resoudre(
            @RequestParam(required = false) String systemeSource, @RequestParam(required = false) String catalogue,
            @RequestParam(required = false) String codeSource,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return CatalogueMappeur.resolution(resolution.traiter(new ResoudreCodeRequete(contexte.locataireId(),
                systemeSource, catalogue, codeSource, Optional.ofNullable(date))));
    }
}
