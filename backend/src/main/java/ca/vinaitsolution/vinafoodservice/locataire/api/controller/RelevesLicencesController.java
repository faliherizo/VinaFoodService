package ca.vinaitsolution.vinafoodservice.locataire.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.api.dto.ReleveLicencesReponse;
import ca.vinaitsolution.vinafoodservice.locataire.api.dto.RelevesLicencesDemande;
import ca.vinaitsolution.vinafoodservice.locataire.api.mappeur.LicencesApiMappeur;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.ListerRelevesLicencesGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RestController;

/** Historique des licences du tenant de la session (ENF-16, ADR 0114) : relevés quotidiens, les plus récents d'abord. */
@RestController
public class RelevesLicencesController {

    static final String CHEMIN = "/api/v1/licences/releves";

    private final ContexteLocataire contexte;
    private final ListerRelevesLicencesGestionnaire liste;

    public RelevesLicencesController(ContexteLocataire contexte, ListerRelevesLicencesGestionnaire liste) {
        this.contexte = contexte;
        this.liste = liste;
    }

    @GetMapping(CHEMIN)
    @Operation(operationId = "listerRelevesLicences", summary = "Relevés quotidiens des licences du tenant : utilisateurs actifs et "
            + "sites actifs, les plus récents d'abord, entre deux jours inclus (ENF-16)")
    public PageReponse<ReleveLicencesReponse> listerRelevesLicences(@ParameterObject @ModelAttribute RelevesLicencesDemande demande) {
        return LicencesApiMappeur.page(liste.traiter(LicencesApiMappeur.requete(contexte.locataireId(), demande)));
    }
}
