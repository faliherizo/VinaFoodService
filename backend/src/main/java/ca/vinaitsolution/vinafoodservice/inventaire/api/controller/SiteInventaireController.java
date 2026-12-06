package ca.vinaitsolution.vinafoodservice.inventaire.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.BilanDemande;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.BilanDenreeReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.PositionDenreeReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.SyntheseSiteReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.mappeur.InventaireMappeur;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.BilanSiteRequete;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.PositionsSiteRequete;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.SyntheseSiteRequete;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire.BilanSiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire.PositionsSiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire.SyntheseSiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import io.swagger.v3.oas.annotations.Operation;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

/** Inventaire d'un site : synthèse, positions par denrée (EF-31, EF-33) et bilan des entrées et utilisations (EF-35) ; 404 hors portée. */
@RestController
public class SiteInventaireController {

    static final String SITE = ReferencesInventaireController.INVENTAIRE + "/sites/{siteId}";

    private final ContexteLocataire contexte;
    private final SyntheseSiteGestionnaire synthese;
    private final PositionsSiteGestionnaire positions;
    private final BilanSiteGestionnaire bilan;

    public SiteInventaireController(ContexteLocataire contexte, SyntheseSiteGestionnaire synthese, PositionsSiteGestionnaire positions,
                                    BilanSiteGestionnaire bilan) {
        this.contexte = contexte;
        this.synthese = synthese;
        this.positions = positions;
        this.bilan = bilan;
    }

    @GetMapping(SITE)
    @Operation(operationId = "lireSyntheseInventaire", summary = "Valeur, denrées à surveiller, dernière prise et prise en cours d'un site")
    public SyntheseSiteReponse synthese(@PathVariable UUID siteId) {
        return InventaireMappeur.synthese(synthese.traiter(new SyntheseSiteRequete(contexte.locataireId(), new SiteId(siteId))));
    }

    @GetMapping(SITE + "/denrees")
    @Operation(operationId = "listerPositionsInventaire", summary = "Inventaire théorique et valeur par denrée d'un site (EF-33, EF-31)")
    public PageReponse<PositionDenreeReponse> positions(@PathVariable UUID siteId, @RequestParam(required = false) Integer page,
                                                       @RequestParam(required = false) Integer taille) {
        return InventaireMappeur.page(positions.traiter(new PositionsSiteRequete(contexte.locataireId(), new SiteId(siteId),
                InventaireMappeur.pagination(page, taille))), InventaireMappeur::position);
    }

    @GetMapping(SITE + "/bilan")
    @Operation(operationId = "lireBilanInventaire", summary = "Quantités entrées et utilisées avec leur valeur, par denrée (EF-35)")
    public PageReponse<BilanDenreeReponse> bilan(@PathVariable UUID siteId, @ParameterObject @ModelAttribute BilanDemande demande) {
        return InventaireMappeur.page(bilan.traiter(new BilanSiteRequete(contexte.locataireId(), new SiteId(siteId),
                Optional.ofNullable(demande.du()), Optional.ofNullable(demande.au()),
                InventaireMappeur.pagination(demande.page(), demande.taille()))), InventaireMappeur::bilan);
    }
}
