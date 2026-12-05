package ca.vinaitsolution.vinafoodservice.cout.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.cout.api.dto.CoutRecetteReponse;
import ca.vinaitsolution.vinafoodservice.cout.api.dto.CoutsRecettesDemande;
import ca.vinaitsolution.vinafoodservice.cout.api.dto.FournisseurSiteReponse;
import ca.vinaitsolution.vinafoodservice.cout.api.mappeur.CoutMappeur;
import ca.vinaitsolution.vinafoodservice.cout.application.requete.FournisseursSiteRequete;
import ca.vinaitsolution.vinafoodservice.cout.application.requete.gestionnaire.CoutsRecettesGestionnaire;
import ca.vinaitsolution.vinafoodservice.cout.application.requete.gestionnaire.FournisseursSiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.SiteId;
import io.swagger.v3.oas.annotations.Operation;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Coût de revient des recettes actives à un site et à une date des prix (EF-08, EF-10, EF-12) et fournisseurs qui desservent le site
 * (VF-06). Un site hors de la portée rend 404.
 */
@RestController
public class CoutRecettesController {

    static final String COUTS = "/api/v1/couts";

    private final ContexteLocataire contexte;
    private final CoutsRecettesGestionnaire couts;
    private final FournisseursSiteGestionnaire fournisseurs;

    public CoutRecettesController(ContexteLocataire contexte, CoutsRecettesGestionnaire couts, FournisseursSiteGestionnaire fournisseurs) {
        this.contexte = contexte;
        this.couts = couts;
        this.fournisseurs = fournisseurs;
    }

    @GetMapping(COUTS + "/recettes")
    @Operation(operationId = "listerCoutsRecettes", summary = "Coût de revient des recettes actives à un site et à une date (EF-08, EF-10)")
    public PageReponse<CoutRecetteReponse> listerCouts(@ParameterObject @ModelAttribute CoutsRecettesDemande demande) {
        return CoutMappeur.couts(couts.traiter(CoutMappeur.requete(contexte.locataireId(), demande)));
    }

    @GetMapping(COUTS + "/sites/{siteId}/fournisseurs")
    @ReferentielBorne
    @Operation(operationId = "listerFournisseursSite", summary = "Fournisseurs des contrats qui desservent le site à la date (EF-10)")
    public List<FournisseurSiteReponse> listerFournisseurs(@PathVariable UUID siteId,
                                                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                                                       LocalDate date) {
        return fournisseurs.traiter(new FournisseursSiteRequete(contexte.locataireId(), new SiteId(siteId), Optional.ofNullable(date)))
                .stream().map(CoutMappeur::fournisseur).toList();
    }
}
