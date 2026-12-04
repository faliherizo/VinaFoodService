package ca.vinaitsolution.vinafoodservice.locataire.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.api.dto.ReleveLicencesReponse;
import ca.vinaitsolution.vinafoodservice.locataire.api.dto.RelevesLicencesDemande;
import ca.vinaitsolution.vinafoodservice.locataire.api.mappeur.LicencesApiMappeur;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.ListerRelevesLicencesPlateformeGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.LocataireIntrouvable;
import io.swagger.v3.oas.annotations.Operation;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Historique des licences d'un tenant dans la console de la plateforme (ENF-16, ADR 0114) ; tenant inconnu : 404. */
@RestController
public class RelevesLicencesPlateformeController {

    static final String CHEMIN = LocataireController.CHEMIN + "/{id}/licences/releves";

    private final ListerRelevesLicencesPlateformeGestionnaire liste;

    public RelevesLicencesPlateformeController(ListerRelevesLicencesPlateformeGestionnaire liste) {
        this.liste = liste;
    }

    @GetMapping(CHEMIN)
    @Operation(operationId = "listerRelevesLicencesLocataire", summary = "Relevés quotidiens des licences d'un tenant, lus dans sa "
            + "portée, les plus récents d'abord (ENF-16)")
    public PageReponse<ReleveLicencesReponse> listerRelevesLicencesLocataire(@PathVariable UUID id,
                                                                            @ParameterObject @ModelAttribute RelevesLicencesDemande demande) {
        return liste.traiter(LicencesApiMappeur.requete(new LocataireId(id), demande)).map(LicencesApiMappeur::page)
                .orElseThrow(LocataireIntrouvable::new);
    }
}
