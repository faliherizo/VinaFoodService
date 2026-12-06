package ca.vinaitsolution.vinafoodservice.inventaire.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.CongelationReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.ReferencesCongelationReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.mappeur.InventaireMappeur;
import ca.vinaitsolution.vinafoodservice.inventaire.api.mappeur.LotsMappeur;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.CongelationsSiteRequete;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.ReferencesCongelationRequete;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire.CongelationsSiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire.ReferencesCongelationGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Lectures du registre de congélation d'un site (VF-12, EF-44) et références de sa saisie ; 404 hors portée. */
@RestController
public class RegistreCongelationController {

    private final ContexteLocataire contexte;
    private final CongelationsSiteGestionnaire registre;
    private final ReferencesCongelationGestionnaire references;

    public RegistreCongelationController(ContexteLocataire contexte, CongelationsSiteGestionnaire registre,
                                         ReferencesCongelationGestionnaire references) {
        this.contexte = contexte;
        this.registre = registre;
        this.references = references;
    }

    @GetMapping(CongelationsController.CONGELATIONS)
    @Operation(operationId = "listerCongelations", summary = "Registre de congélation : au congélateur, ou tout le registre (« tout »)")
    public PageReponse<CongelationReponse> congelations(@PathVariable UUID siteId, @RequestParam(required = false) Integer page,
                                                        @RequestParam(required = false) Integer taille,
                                                        @RequestParam(required = false) Boolean tout) {
        return InventaireMappeur.page(registre.traiter(new CongelationsSiteRequete(contexte.locataireId(), new SiteId(siteId),
                Boolean.TRUE.equals(tout), InventaireMappeur.pagination(page, taille))), LotsMappeur::congelation);
    }

    @GetMapping(SiteInventaireController.SITE + "/references-congelation")
    @Operation(operationId = "lireReferencesCongelation", summary = "Lieux de stockage, durées de conservation et surplus congelables d'un site")
    public ReferencesCongelationReponse references(@PathVariable UUID siteId) {
        return LotsMappeur.references(references.traiter(new ReferencesCongelationRequete(contexte.locataireId(), new SiteId(siteId))));
    }
}
