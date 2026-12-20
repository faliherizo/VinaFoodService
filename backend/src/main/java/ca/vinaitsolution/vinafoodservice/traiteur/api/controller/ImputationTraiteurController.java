package ca.vinaitsolution.vinafoodservice.traiteur.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.traiteur.api.dto.ImputationTraiteurDemande;
import ca.vinaitsolution.vinafoodservice.traiteur.api.dto.ImputationTraiteurReponse;
import ca.vinaitsolution.vinafoodservice.traiteur.api.mappeur.TraiteurApiMappeur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.RemplacerImputationTraiteurCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.gestionnaire.RemplacerImputationTraiteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.LireImputationTraiteurRequete;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire.LireImputationTraiteurGestionnaire;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;

/**
 * Paramètres d'imputation des services de traiteur servis (VF-48, ADR 0176) : catégorie budgétaire du traiteur et forfaits par
 * personne de chaque type de service, versionnés (ADR 0040). Ressource distincte des paramètres de VF-30, qui se remplacent en bloc.
 */
@RestController
@RequestMapping(ImputationTraiteurController.CHEMIN)
public class ImputationTraiteurController {

    static final String CHEMIN = ParametresTraiteurController.CHEMIN + "/imputation";
    /** Type des réponses d'erreur (RFC 9457). */
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final LireImputationTraiteurGestionnaire lecture;
    private final RemplacerImputationTraiteurGestionnaire remplacement;

    public ImputationTraiteurController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                        LireImputationTraiteurGestionnaire lecture, RemplacerImputationTraiteurGestionnaire remplacement) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.remplacement = remplacement;
    }

    @GetMapping
    @Operation(operationId = "lireImputationTraiteur", summary = "Catégorie budgétaire et forfaits par personne du traiteur (VF-48)")
    @ApiResponse(responseCode = "200", description = "Paramètres ; CONSOMMATION sans forfait à la version 0 s'ils n'ont jamais été enregistrés",
            headers = @Header(name = HttpHeaders.ETAG, description = "Version courante, à renvoyer en If-Match",
                    schema = @Schema(type = "string", example = "\"0\"")))
    public ResponseEntity<ImputationTraiteurReponse> lireImputationTraiteur() {
        ImputationTraiteurReponse imputation = TraiteurApiMappeur.imputation(lecture.traiter(
                new LireImputationTraiteurRequete(contexte.locataireId())));
        return ResponseEntity.ok().eTag(VersionTraducteur.etiquette(new VersionAgregat(imputation.version()))).body(imputation);
    }

    @PutMapping
    @Operation(operationId = "remplacerImputationTraiteur",
            summary = "Remplace la catégorie budgétaire et les forfaits du traiteur, sur la version lue (VF-48)")
    @ApiResponse(responseCode = "204", description = "Paramètres remplacés ; ils s'appliquent aux services servis ensuite",
            headers = @Header(name = HttpHeaders.ETAG, description = "Nouvelle version",
                    schema = @Schema(type = "string", example = "\"1\"")))
    @ApiResponse(responseCode = "400", description = "Catégorie, type ou montant invalide, par champ ; If-Match illisible",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Version dépassée : problème portant auteur et modifieLe", content = @Content(
            mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "428", description = "If-Match absent ou « * » : aucune écriture aveugle", content = @Content(
            mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> remplacerImputationTraiteur(@Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND,
                                                                    required = true, description = "Version lue (ETag) : \"0\"")
                                                            // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                                            @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false)
                                                            String siCorrespond,
                                                            @RequestBody ImputationTraiteurDemande demande) {
        VersionAgregat versionLue = VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond));
        List<RemplacerImputationTraiteurCommande.Forfait> forfaits = Optional.ofNullable(demande.forfaits()).orElseGet(List::of).stream()
                .map(forfait -> new RemplacerImputationTraiteurCommande.Forfait(forfait.typeTraiteurId(), forfait.montantParPersonne()))
                .toList();
        long nouvelle = remplacement.traiter(new RemplacerImputationTraiteurCommande(contexte.locataireId(), versionLue,
                new RemplacerImputationTraiteurCommande.Saisie(demande.categorie(), forfaits), utilisateur.acteur())).version();
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(nouvelle))).build();
    }
}
