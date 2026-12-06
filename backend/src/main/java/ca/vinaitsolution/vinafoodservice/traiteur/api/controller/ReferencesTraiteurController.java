package ca.vinaitsolution.vinafoodservice.traiteur.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.traiteur.api.dto.DenreeTraiteurReponse;
import ca.vinaitsolution.vinafoodservice.traiteur.api.dto.MetsTraiteurReponse;
import ca.vinaitsolution.vinafoodservice.traiteur.api.dto.ReferencesTraiteurReponse;
import ca.vinaitsolution.vinafoodservice.traiteur.api.mappeur.TraiteurApiMappeur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.ListerMetsTraiteurRequete;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.RechercherDenreesTraiteurRequete;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.ReferencesTraiteurRequete;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire.ListerMetsTraiteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire.RechercherDenreesTraiteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire.ReferencesTraiteurGestionnaire;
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

/** Référentiels du service de traiteur (VF-30, EF-57) : types de service, sites, délai ; mets et denrées proposables. */
@RestController
@RequestMapping(ReferencesTraiteurController.CHEMIN)
public class ReferencesTraiteurController {

    static final String CHEMIN = "/api/v1/traiteur";
    /** Type des réponses d'erreur (RFC 9457). */
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ReferencesTraiteurGestionnaire references;
    private final ListerMetsTraiteurGestionnaire mets;
    private final RechercherDenreesTraiteurGestionnaire denrees;

    public ReferencesTraiteurController(ContexteLocataire contexte, ReferencesTraiteurGestionnaire references,
                                       ListerMetsTraiteurGestionnaire mets, RechercherDenreesTraiteurGestionnaire denrees) {
        this.contexte = contexte;
        this.references = references;
        this.mets = mets;
        this.denrees = denrees;
    }

    @GetMapping("/references")
    @Operation(operationId = "lireReferencesTraiteur", summary = "Types de service, unités, sites de la portée et délai minimal (VF-30)")
    @ApiResponse(responseCode = "200", description = "Référentiels ; cataloguesManquants nomme les rôles que le tenant n'a pas désignés")
    public ReferencesTraiteurReponse lireReferencesTraiteur() {
        return TraiteurApiMappeur.references(references.traiter(new ReferencesTraiteurRequete(contexte.locataireId())));
    }

    @GetMapping("/mets")
    @Operation(operationId = "listerMetsTraiteur", summary = "Mets actifs du bottin, par nom, proposables par le chef (VF-30)")
    @ApiResponse(responseCode = "200", description = "Page de mets")
    public PageReponse<MetsTraiteurReponse> listerMetsTraiteur(@RequestParam(required = false) Integer page,
                                                              @RequestParam(required = false) Integer taille) {
        return TraiteurApiMappeur.page(mets.traiter(new ListerMetsTraiteurRequete(contexte.locataireId(),
                TraiteurApiMappeur.pagination(page, taille))), TraiteurApiMappeur::mets);
    }

    @GetMapping("/denrees")
    @Operation(operationId = "rechercherDenreesTraiteur", summary = "Denrées actives proposables, au plus 20 (VF-30)")
    @ApiResponse(responseCode = "200", description = "Denrées dont le nom ou le code contient le texte")
    @ApiResponse(responseCode = "400", description = "Texte de moins de 2 ou de plus de 100 caractères", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public List<DenreeTraiteurReponse> rechercherDenreesTraiteur(@RequestParam(required = false) String texte) {
        return denrees.traiter(new RechercherDenreesTraiteurRequete(contexte.locataireId(), texte)).stream()
                .map(TraiteurApiMappeur::denree).toList();
    }
}
