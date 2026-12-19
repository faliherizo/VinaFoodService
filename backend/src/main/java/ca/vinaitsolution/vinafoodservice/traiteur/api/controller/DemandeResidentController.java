package ca.vinaitsolution.vinafoodservice.traiteur.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.traiteur.api.dto.DemandeTraiteurCreeeReponse;
import ca.vinaitsolution.vinafoodservice.traiteur.api.dto.DemandeTraiteurDemande;
import ca.vinaitsolution.vinafoodservice.traiteur.api.dto.MaDemandeTraiteurReponse;
import ca.vinaitsolution.vinafoodservice.traiteur.api.mappeur.TraiteurApiMappeur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.DeposerDemandeCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.gestionnaire.DeposerDemandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.MesDemandesRequete;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire.MesDemandesGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DemandeId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.Optional;

/**
 * Espace résident du service de traiteur (VF-30, EF-57) : déposer une demande et suivre « Mes demandes » — les siennes seulement
 * (ADR 0101).
 */
@RestController
@RequestMapping(ReferencesTraiteurController.CHEMIN)
public class DemandeResidentController {

    static final String DEMANDES = ReferencesTraiteurController.CHEMIN + "/demandes";
    /** Type des réponses d'erreur (RFC 9457). */
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final DeposerDemandeGestionnaire depot;
    private final MesDemandesGestionnaire mesDemandes;

    public DemandeResidentController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, DeposerDemandeGestionnaire depot,
                                     MesDemandesGestionnaire mesDemandes) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.depot = depot;
        this.mesDemandes = mesDemandes;
    }

    @PostMapping("/demandes")
    @Operation(operationId = "deposerDemandeTraiteur", summary = "Dépose une demande de service de traiteur (VF-30, EF-57)")
    @ApiResponse(responseCode = "201", description = "Demande soumise à l'examen du chef")
    @ApiResponse(responseCode = "400", description = "Saisie invalide, nommée par champ ; traiteur.demande.delai-insuffisant sous le délai "
            + "minimal du tenant ; "
            + "traiteur.avis.consentement-requis, traiteur.avis.canal-inactif ou traiteur.avis.courriel-invalide sur l'adresse d'avis",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<DemandeTraiteurCreeeReponse> deposerDemandeTraiteur(@RequestBody DemandeTraiteurDemande demande) {
        DemandeId id = depot.traiter(new DeposerDemandeCommande(contexte.locataireId(), utilisateur.acteur(),
                Optional.ofNullable(demande.siteId()), TraiteurApiMappeur.besoin(demande), TraiteurApiMappeur.avis(demande)));
        return ResponseEntity.created(URI.create(DEMANDES + "/" + id.valeur())).body(new DemandeTraiteurCreeeReponse(id.valeur()));
    }

    @GetMapping("/mes-demandes")
    @Operation(operationId = "listerMesDemandesTraiteur", summary = "Demandes de la personne authentifiée, récentes d'abord (VF-30)")
    @ApiResponse(responseCode = "200", description = "Page de demandes, état et dernier message du chef")
    public PageReponse<MaDemandeTraiteurReponse> listerMesDemandesTraiteur(@RequestParam(required = false) Integer page,
                                                                          @RequestParam(required = false) Integer taille) {
        return TraiteurApiMappeur.page(mesDemandes.traiter(new MesDemandesRequete(contexte.locataireId(), utilisateur.acteur(),
                TraiteurApiMappeur.pagination(page, taille))), TraiteurApiMappeur::maDemande);
    }
}
