package ca.vinaitsolution.vinafoodservice.production.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.production.api.dto.IdentifiantCreeReponse;
import ca.vinaitsolution.vinafoodservice.production.api.dto.PerteDemande;
import ca.vinaitsolution.vinafoodservice.production.api.dto.PerteReponse;
import ca.vinaitsolution.vinafoodservice.production.api.dto.PertesDemande;
import ca.vinaitsolution.vinafoodservice.production.api.mappeur.ProductionApiMappeur;
import ca.vinaitsolution.vinafoodservice.production.application.commande.EnregistrerPerteCommande;
import ca.vinaitsolution.vinafoodservice.production.application.commande.gestionnaire.EnregistrerPerteGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.application.requete.ListerPertesRequete;
import ca.vinaitsolution.vinafoodservice.production.application.requete.gestionnaire.ListerPertesGestionnaire;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.PerteId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.Optional;

/** Registre des pertes d'un site, par catégories et causes (VF-13, EF-46, EF-50), en ajout seul. */
@RestController
@RequestMapping(PerteController.CHEMIN)
public class PerteController {

    static final String CHEMIN = ReferencesProductionController.CHEMIN + "/pertes";
    /** Type des réponses d'erreur (RFC 9457). */
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final ListerPertesGestionnaire liste;
    private final EnregistrerPerteGestionnaire enregistrement;

    public PerteController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, ListerPertesGestionnaire liste,
                           EnregistrerPerteGestionnaire enregistrement) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.liste = liste;
        this.enregistrement = enregistrement;
    }

    @GetMapping
    @Operation(operationId = "listerPertes", summary = "Pertes en vigueur d'un site sur une période d'au plus 31 jours (VF-13)")
    @ApiResponse(responseCode = "200", description = "Récentes d'abord ; valeur rendue à qui lit les coûts du site")
    @ApiResponse(responseCode = "400", description = "Période invalide", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Site absent du tenant ou hors de la portée de lecture", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public PageReponse<PerteReponse> listerPertes(@ParameterObject @ModelAttribute PertesDemande demande) {
        return ProductionApiMappeur.page(liste.traiter(new ListerPertesRequete(contexte.locataireId(), ProductionApiMappeur.criteres(demande),
                ProductionApiMappeur.pagination(demande.page(), demande.taille()))), ProductionApiMappeur::perte);
    }

    @PostMapping
    @Operation(operationId = "enregistrerPerte", summary = "Inscrit une perte au registre (VF-13, EF-46, EF-50)")
    @ApiResponse(responseCode = "201", description = "Perte inscrite ; PerteEnregistree publié")
    @ApiResponse(responseCode = "400", description = "Saisie invalide, nommée par champ ; production.perte.depasse-production à confirmer (EF-63)",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<IdentifiantCreeReponse> enregistrerPerte(@RequestBody PerteDemande demande) {
        PerteDemande.ObjetPerteDemande objet = Optional.ofNullable(demande.objet()).orElseGet(() -> new PerteDemande.ObjetPerteDemande(null, null));
        PerteId id = enregistrement.traiter(new EnregistrerPerteCommande(contexte.locataireId(),
                new EnregistrerPerteCommande.Constat(Optional.ofNullable(demande.siteId()), Optional.ofNullable(demande.jour()),
                        Optional.ofNullable(demande.typeRepasId()),
                        new EnregistrerPerteCommande.Objet(objet.nature(), Optional.ofNullable(objet.id())), demande.quantite()),
                new EnregistrerPerteCommande.Classement(Optional.ofNullable(demande.categorieId()), Optional.ofNullable(demande.causeId()),
                        Optional.ofNullable(demande.lieuId()), demande.commentaire()),
                Boolean.TRUE.equals(demande.confirmerDepassement()), utilisateur.acteur()));
        return ResponseEntity.created(URI.create(CHEMIN + "/" + id.valeur())).body(new IdentifiantCreeReponse(id.valeur()));
    }
}
