package ca.vinaitsolution.vinafoodservice.referentiel.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.referentiel.api.dto.CatalogueReponse;
import ca.vinaitsolution.vinafoodservice.referentiel.api.dto.ModificationCatalogueDemande;
import ca.vinaitsolution.vinafoodservice.referentiel.api.mappeur.CatalogueMappeur;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.ModifierCatalogueCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.ModifierCatalogueGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.requete.LireCatalogueRequete;
import ca.vinaitsolution.vinafoodservice.referentiel.application.requete.gestionnaire.LireCatalogueGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.CatalogueIntrouvable;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CatalogueId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

/**
 * Un catalogue et la modification de ses libellés (MT-04 bis) sous verrou optimiste (EF-03, ADR 0040) : la lecture rend
 * {@code ETag}, la modification exige {@code If-Match} ; 428 sans version, 409 nommant l'auteur si la version lue est dépassée.
 */
@RestController
@RequestMapping(CatalogueController.CHEMIN + "/{id}")
public class EditionCatalogueController {

    /** Type des réponses d'erreur (RFC 9457). */
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final LireCatalogueGestionnaire lecture;
    private final ModifierCatalogueGestionnaire modification;

    public EditionCatalogueController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, LireCatalogueGestionnaire lecture,
                                      ModifierCatalogueGestionnaire modification) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.modification = modification;
    }

    @GetMapping
    @Operation(operationId = "lireCatalogue", summary = "Version courante d'un catalogue (EF-03)")
    @ApiResponse(responseCode = "200", description = "Catalogue et sa version courante",
            headers = @Header(name = HttpHeaders.ETAG, description = "Version courante, à renvoyer en If-Match",
                    schema = @Schema(type = "string", example = "\"3\"")))
    @ApiResponse(responseCode = "404", description = "Catalogue absent du tenant", content = @Content(
            mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<CatalogueReponse> lire(@PathVariable UUID id) {
        CatalogueReponse catalogue = lecture.traiter(new LireCatalogueRequete(contexte.locataireId(), new CatalogueId(id)))
                .map(CatalogueMappeur::catalogue).orElseThrow(CatalogueIntrouvable::new);
        return ResponseEntity.ok().eTag(VersionTraducteur.etiquette(new VersionAgregat(catalogue.version()))).body(catalogue);
    }

    @PutMapping
    @Operation(operationId = "modifierCatalogue", summary = "Libellés d'un catalogue, sur la version lue (MT-04 bis, EF-03)")
    @ApiResponse(responseCode = "204", description = "Libellés enregistrés",
            headers = @Header(name = HttpHeaders.ETAG, description = "Nouvelle version",
                    schema = @Schema(type = "string", example = "\"4\"")))
    @ApiResponse(responseCode = "400", description = "Libellés invalides ou If-Match illisible (W/, liste)", content = @Content(
            mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Catalogue absent du tenant", content = @Content(
            mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Version dépassée : problème portant auteur (nom affiché) et modifieLe",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "428", description = "If-Match absent ou « * » : aucune écriture aveugle", content = @Content(
            mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> modifier(@PathVariable UUID id,
                                         @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                 description = "Version lue (ETag), étiquette forte : \"3\"")
                                         // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                         @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                         @RequestBody ModificationCatalogueDemande demande) {
        VersionAgregat versionLue = VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond));
        VersionAgregat nouvelle = modification.traiter(new ModifierCatalogueCommande(contexte.locataireId(), new CatalogueId(id),
                demande.libelles(), versionLue, utilisateur.acteur()));
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(nouvelle)).build();
    }
}
