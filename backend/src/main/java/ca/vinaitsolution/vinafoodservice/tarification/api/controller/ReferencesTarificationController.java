package ca.vinaitsolution.vinafoodservice.tarification.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.tarification.api.dto.ReferencesTarificationReponse;
import ca.vinaitsolution.vinafoodservice.tarification.api.dto.ResumeQuarantaineReponse;
import ca.vinaitsolution.vinafoodservice.tarification.api.mappeur.TarificationMappeur;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.LireReferencesTarificationRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.LireResumeQuarantaineRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.LireReferencesTarificationGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.LireResumeQuarantaineGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Références de saisie (fournisseurs, sites) et résumé de la quarantaine des prix (EF-09, EF-43). */
@RestController
public class ReferencesTarificationController {

    static final String TARIFICATION = "/api/v1/tarification";

    private final ContexteLocataire contexte;
    private final LireReferencesTarificationGestionnaire references;
    private final LireResumeQuarantaineGestionnaire quarantaine;

    public ReferencesTarificationController(ContexteLocataire contexte, LireReferencesTarificationGestionnaire references,
                                            LireResumeQuarantaineGestionnaire quarantaine) {
        this.contexte = contexte;
        this.references = references;
        this.quarantaine = quarantaine;
    }

    @GetMapping(TARIFICATION + "/references")
    @Operation(operationId = "lireReferencesTarification", summary = "Fournisseurs et sites du tenant, pour la saisie (EF-09, EF-43)")
    public ReferencesTarificationReponse lireReferences() {
        return TarificationMappeur.references(references.traiter(new LireReferencesTarificationRequete(contexte.locataireId())));
    }

    @GetMapping(TARIFICATION + "/quarantaine")
    @Operation(operationId = "lireResumeQuarantaine", summary = "Lignes en quarantaine, listes en examen et listes rejetées (EF-09)")
    public ResumeQuarantaineReponse lireQuarantaine() {
        return TarificationMappeur.resume(quarantaine.traiter(new LireResumeQuarantaineRequete(contexte.locataireId())));
    }
}
