package ca.vinaitsolution.vinafoodservice.finance.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.ParametresControleDemande;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.ParametresControleReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.mappeur.ControlePrixApiMappeur;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.RemplacerParametresControleCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.RemplacerParametresControleGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.LireParametresControleRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.LireParametresControleGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ParametresControleVue;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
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

import java.util.Optional;

/** Tolérances d'écart du contrôle des prix et seuil de double contrôle des demandes (VF-21), données du tenant versionnées (ADR 0005). */
@RestController
@RequestMapping(ParametresControleController.CHEMIN)
public class ParametresControleController {

    static final String CHEMIN = ControlePrixController.CHEMIN + "/parametres";
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final LireParametresControleGestionnaire lecture;
    private final RemplacerParametresControleGestionnaire remplacement;

    public ParametresControleController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                        LireParametresControleGestionnaire lecture, RemplacerParametresControleGestionnaire remplacement) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.remplacement = remplacement;
    }

    @GetMapping
    @Operation(operationId = "lireParametresControlePrix", summary = "Tolérances d'écart et seuil de double contrôle ; la version est rendue en ETag")
    @ApiResponse(responseCode = "200", description = "Paramètres (version 0, tolérances nulles et aucun seuil s'ils n'ont jamais été enregistrés)")
    public ResponseEntity<ParametresControleReponse> lireParametresControlePrix() {
        ParametresControleVue vue = lecture.traiter(new LireParametresControleRequete(contexte.locataireId())).orElseThrow();
        return ResponseEntity.ok().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(vue.version())))
                .body(ControlePrixApiMappeur.parametres(vue));
    }

    @PutMapping
    @Operation(operationId = "remplacerParametresControlePrix", summary = "Remplace les tolérances d'écart, le seuil de double contrôle et les canaux de réponse aux demandes, sur la version lue")
    @ApiResponse(responseCode = "204", description = "Paramètres enregistrés ; nouvelle version en ETag")
    @ApiResponse(responseCode = "400", description = "Tolérance, seuil ou canal de réponse invalide", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> remplacerParametresControlePrix(@Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND,
                                                                        required = true, description = "Version lue (ETag) : \"0\" la première fois")
                                                                // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                                                @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false)
                                                                String siCorrespond, @RequestBody ParametresControleDemande demande) {
        long version = remplacement.traiter(new RemplacerParametresControleCommande(contexte.locataireId(),
                VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)), new RemplacerParametresControleCommande.Valeurs(
                Optional.ofNullable(demande.tolerancePourcentage()), Optional.ofNullable(demande.toleranceMontant()),
                Optional.ofNullable(demande.seuilDoubleControle()), Optional.ofNullable(demande.reponseDemandes())),
                utilisateur.acteur())).version();
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(version))).build();
    }
}
