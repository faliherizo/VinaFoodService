package ca.vinaitsolution.vinafoodservice.finance.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.TauxChangeCreeReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.TauxChangeDemande;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.TauxChangeFiltreDemande;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.TauxChangeReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.mappeur.FinanceApiMappeur;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.AjouterTauxChangeCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.AjouterTauxChangeGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ListerTauxChangeRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ListerTauxChangeGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.TauxChangeCreeVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.TauxChangeVue;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.Optional;

/**
 * Référentiel des taux de change du tenant (VF-44, EF-51 ; ADR 0172) : taux datés vers la devise de tenue, en ajout seul. Réservé à
 * la personne qui paramètre la finance.
 */
@RestController
@RequestMapping(TauxChangeController.CHEMIN)
public class TauxChangeController {

    static final String CHEMIN = "/api/v1/finance/taux-change";
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final ListerTauxChangeGestionnaire liste;
    private final AjouterTauxChangeGestionnaire ajout;

    public TauxChangeController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, ListerTauxChangeGestionnaire liste,
                                AjouterTauxChangeGestionnaire ajout) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.liste = liste;
        this.ajout = ajout;
    }

    @GetMapping
    @Operation(operationId = "listerTauxChange", summary = "Taux de change du tenant, de la date d'effet la plus récente à la plus ancienne")
    @ApiResponse(responseCode = "200", description = "Page des taux de change")
    @ApiResponse(responseCode = "400", description = "Devise ou pagination invalide", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public PageReponse<TauxChangeReponse> listerTauxChange(@ParameterObject @ModelAttribute TauxChangeFiltreDemande demande) {
        return FinanceApiMappeur.page(liste.traiter(new ListerTauxChangeRequete(contexte.locataireId(), Optional.ofNullable(demande.devise()),
                FinanceApiMappeur.pagination(demande.page(), demande.taille()))), TauxChangeController::reponse);
    }

    @PostMapping
    @Operation(operationId = "ajouterTauxChange", summary = "Ajoute un taux de change daté vers la devise de tenue (le dernier ajouté fait foi à date égale)")
    @ApiResponse(responseCode = "201", description = "Taux ajouté")
    @ApiResponse(responseCode = "400", description = "Saisie invalide, nommée par champ", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<TauxChangeCreeReponse> ajouterTauxChange(@RequestBody TauxChangeDemande demande) {
        TauxChangeCreeVue cree = ajout.traiter(new AjouterTauxChangeCommande(contexte.locataireId(), Optional.ofNullable(demande.devise()),
                Optional.ofNullable(demande.dateEffet()), Optional.ofNullable(demande.taux()), utilisateur.acteur()));
        return ResponseEntity.created(URI.create(CHEMIN + "/" + cree.id())).body(new TauxChangeCreeReponse(cree.id()));
    }

    private static TauxChangeReponse reponse(TauxChangeVue vue) {
        return new TauxChangeReponse(vue.id(), vue.devise(), vue.dateEffet(), vue.taux(), vue.source(), vue.ajoutePar(), vue.ajouteLe());
    }
}
