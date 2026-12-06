package ca.vinaitsolution.vinafoodservice.finance.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.MetsFinanceDemande;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.ObjetFinanceReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.ReferencesFinanceReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.mappeur.FinanceApiMappeur;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ListerMetsFinanceRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.RechercherDenreesFinanceRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ReferencesFinanceRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ListerMetsFinanceGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.RechercherDenreesFinanceGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ReferencesFinanceGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;

/** Référentiels de l'écran des transferts (VF-23) : types de charges, unités, sites, seuil ; denrées et mets transférables. */
@RestController
@RequestMapping(ReferencesFinanceController.CHEMIN)
public class ReferencesFinanceController {

    static final String CHEMIN = "/api/v1/finance";
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ReferencesFinanceGestionnaire references;
    private final RechercherDenreesFinanceGestionnaire denrees;
    private final ListerMetsFinanceGestionnaire mets;

    public ReferencesFinanceController(ContexteLocataire contexte, ReferencesFinanceGestionnaire references,
                                       RechercherDenreesFinanceGestionnaire denrees, ListerMetsFinanceGestionnaire mets) {
        this.contexte = contexte;
        this.references = references;
        this.denrees = denrees;
        this.mets = mets;
    }

    @GetMapping("/references")
    @Operation(operationId = "lireReferencesFinance", summary = "Types de charges internes, unités, sites et seuil d'approbation du tenant")
    @ApiResponse(responseCode = "200", description = "Référentiels ; un rôle de catalogue non désigné est nommé dans cataloguesManquants")
    public ReferencesFinanceReponse lireReferencesFinance() {
        return FinanceApiMappeur.references(references.traiter(new ReferencesFinanceRequete(contexte.locataireId())));
    }

    @GetMapping("/denrees")
    @Operation(operationId = "rechercherDenreesFinance", summary = "Denrées actives à transférer, par nom ou code (au plus 20)")
    @ApiResponse(responseCode = "200", description = "Denrées avec leur unité principale")
    @ApiResponse(responseCode = "400", description = "Texte de moins de 2 caractères", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public List<ObjetFinanceReponse> rechercherDenreesFinance(@RequestParam(name = "texte", required = false) String texte) {
        return denrees.traiter(new RechercherDenreesFinanceRequete(contexte.locataireId(), Optional.ofNullable(texte))).stream()
                .map(FinanceApiMappeur::objet).toList();
    }

    @GetMapping("/mets")
    @Operation(operationId = "listerMetsFinance", summary = "Mets actifs qu'une production centralisée peut transférer, par nom")
    @ApiResponse(responseCode = "200", description = "Page des mets actifs (en portions)")
    public PageReponse<ObjetFinanceReponse> listerMetsFinance(@ParameterObject @ModelAttribute MetsFinanceDemande demande) {
        return FinanceApiMappeur.page(mets.traiter(new ListerMetsFinanceRequete(contexte.locataireId(),
                FinanceApiMappeur.pagination(demande.page(), demande.taille()))), FinanceApiMappeur::objet);
    }
}
