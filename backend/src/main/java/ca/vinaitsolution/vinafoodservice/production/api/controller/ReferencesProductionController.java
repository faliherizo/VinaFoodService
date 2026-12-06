package ca.vinaitsolution.vinafoodservice.production.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.production.api.dto.DenreeProductionReponse;
import ca.vinaitsolution.vinafoodservice.production.api.dto.MetsProductionReponse;
import ca.vinaitsolution.vinafoodservice.production.api.dto.ReferencesProductionReponse;
import ca.vinaitsolution.vinafoodservice.production.api.mappeur.ProductionApiMappeur;
import ca.vinaitsolution.vinafoodservice.production.application.requete.ListerMetsRequete;
import ca.vinaitsolution.vinafoodservice.production.application.requete.RechercherDenreesRequete;
import ca.vinaitsolution.vinafoodservice.production.application.requete.ReferencesProductionRequete;
import ca.vinaitsolution.vinafoodservice.production.application.requete.gestionnaire.ListerMetsGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.application.requete.gestionnaire.RechercherDenreesGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.application.requete.gestionnaire.ReferencesProductionGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Référentiels, mets et denrées proposés aux saisies de la production (VF-13). */
@RestController
@RequestMapping(ReferencesProductionController.CHEMIN)
public class ReferencesProductionController {

    static final String CHEMIN = "/api/v1/production";
    /** Type des réponses d'erreur (RFC 9457). */
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final Gestionnaires gestionnaires;

    /** Cas d'utilisation servis par la ressource. */
    public record Gestionnaires(ReferencesProductionGestionnaire references, ListerMetsGestionnaire mets,
                                RechercherDenreesGestionnaire denrees) {
    }

    public ReferencesProductionController(ContexteLocataire contexte, ReferencesProductionGestionnaire references,
                                          ListerMetsGestionnaire mets, RechercherDenreesGestionnaire denrees) {
        this.contexte = contexte;
        this.gestionnaires = new Gestionnaires(references, mets, denrees);
    }

    @GetMapping("/references")
    @LectureComposeeBornee(borne = "quatre référentiels bornés (≤ 200 valeurs chacun) et les lieux d'un site (≤ 200)")
    @Operation(operationId = "lireReferencesProduction", summary = "Types de repas, catégories et causes de pertes, unités et lieux d'un site (VF-13)")
    @ApiResponse(responseCode = "200", description = "Valeurs des catalogues désignés, retirées comprises ; rôles non désignés nommés")
    @ApiResponse(responseCode = "404", description = "Site absent du tenant ou hors de la portée de lecture", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public ReferencesProductionReponse lireReferencesProduction(@RequestParam UUID siteId) {
        return ProductionApiMappeur.references(gestionnaires.references().traiter(new ReferencesProductionRequete(contexte.locataireId(),
                new SiteId(siteId))));
    }

    @GetMapping("/mets")
    @Operation(operationId = "listerMetsProduction", summary = "Mets du bottin ayant une version active, par nom (VF-13)")
    public PageReponse<MetsProductionReponse> listerMetsProduction(@RequestParam(defaultValue = "1") int page,
                                                                   @RequestParam(defaultValue = "" + Pagination.TAILLE_PAR_DEFAUT)
                                                                   int taille) {
        return ProductionApiMappeur.page(gestionnaires.mets().traiter(new ListerMetsRequete(contexte.locataireId(),
                new Pagination(page, taille))), ProductionApiMappeur::mets);
    }

    @GetMapping("/denrees")
    @ReferentielBorne
    @Operation(operationId = "rechercherDenreesProduction", summary = "Au plus 20 denrées actives dont le nom ou le code contient le texte (VF-13)")
    @ApiResponse(responseCode = "400", description = "Texte de moins de 2 ou de plus de 100 caractères", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public List<DenreeProductionReponse> rechercherDenreesProduction(@RequestParam(required = false) String texte) {
        return gestionnaires.denrees().traiter(new RechercherDenreesRequete(contexte.locataireId(), texte)).stream()
                .map(ProductionApiMappeur::denree).toList();
    }
}
