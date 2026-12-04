package ca.vinaitsolution.vinafoodservice.organisation.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.organisation.api.dto.InstallationReponse;
import ca.vinaitsolution.vinafoodservice.organisation.api.dto.ModificationInstallationDemande;
import ca.vinaitsolution.vinafoodservice.organisation.api.mappeur.OrganisationMappeur;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.ModifierInstallationCommande;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire.ModifierInstallationGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.LireInstallationRequete;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.gestionnaire.LireInstallationGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.InstallationIntrouvable;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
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
import java.util.OptionalInt;
import java.util.UUID;

/**
 * Un site et sa modification (VF-01d, EF-61) sous verrou optimiste (ADR 0040) : la lecture rend {@code ETag}, la modification
 * exige {@code If-Match} ; 428 sans version, 409 nommant l'auteur si la version lue est dépassée.
 */
@RestController
@RequestMapping(EditionInstallationController.CHEMIN)
public class EditionInstallationController {

    static final String CHEMIN = "/api/v1/installations/{id}";
    /** Type des réponses d'erreur (RFC 9457). */
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final LireInstallationGestionnaire lecture;
    private final ModifierInstallationGestionnaire modification;

    public EditionInstallationController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                         LireInstallationGestionnaire lecture, ModifierInstallationGestionnaire modification) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.modification = modification;
    }

    @GetMapping
    @Operation(operationId = "lireInstallation", summary = "Un site et sa version courante (VF-01d)")
    @ApiResponse(responseCode = "200", description = "Site et sa version courante",
            headers = @Header(name = HttpHeaders.ETAG, description = "Version courante, à renvoyer en If-Match",
                    schema = @Schema(type = "string", example = "\"3\"")))
    @ApiResponse(responseCode = "404", description = "Site absent du tenant ou hors de la portée de lecture", content = @Content(
            mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<InstallationReponse> lireInstallation(@PathVariable UUID id) {
        InstallationReponse installation = lecture.traiter(new LireInstallationRequete(contexte.locataireId(), new InstallationId(id)))
                .map(OrganisationMappeur::installation).orElseThrow(InstallationIntrouvable::new);
        return ResponseEntity.ok().eTag(VersionTraducteur.etiquette(new VersionAgregat(installation.version())))
                .body(installation);
    }

    @PutMapping
    @Operation(operationId = "modifierInstallation", summary = "Nom, fuseau, région et capacité d'un site, sur la version lue (VF-01d)")
    @ApiResponse(responseCode = "204", description = "Site modifié",
            headers = @Header(name = HttpHeaders.ETAG, description = "Nouvelle version",
                    schema = @Schema(type = "string", example = "\"4\"")))
    @ApiResponse(responseCode = "400", description = "Saisie invalide (par champ) ou If-Match illisible (W/, liste)",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Site absent du tenant ou hors de la portée d'administration",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Version dépassée : problème portant auteur (nom affiché) et modifieLe",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "Site fermé : il ne se modifie plus", content = @Content(
            mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "428", description = "If-Match absent ou « * » : aucune écriture aveugle", content = @Content(
            mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> modifierInstallation(@PathVariable UUID id,
                                                     @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND,
                                                             required = true, description = "Version lue (ETag), étiquette forte : \"3\"")
                                                     // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                                     @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false)
                                                     String siCorrespond,
                                                     @RequestBody ModificationInstallationDemande demande) {
        VersionAgregat versionLue = VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond));
        VersionAgregat nouvelle = modification.traiter(new ModifierInstallationCommande(contexte.locataireId(),
                new InstallationId(id), versionLue, demande.nom(),
                new ModifierInstallationCommande.Reglage(Optional.ofNullable(demande.fuseau()), Optional.ofNullable(demande.regionId()),
                        demande.capacite() == null ? OptionalInt.empty() : OptionalInt.of(demande.capacite())),
                utilisateur.acteur()));
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(nouvelle)).build();
    }
}
