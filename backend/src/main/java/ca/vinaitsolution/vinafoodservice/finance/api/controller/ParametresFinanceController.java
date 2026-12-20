package ca.vinaitsolution.vinafoodservice.finance.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.ParametresFinanceDemande;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.ParametresFinanceReponse;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.RemplacerParametresFinanceCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.RemplacerParametresFinanceGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.LireParametresFinanceRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.LireParametresFinanceGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ParametresFinanceVue;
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

/** Paramètres financiers du tenant (VF-23) : seuil d'approbation des transferts et devise de tenue (VF-44), versionnés (ADR 0040). */
@RestController
@RequestMapping(ParametresFinanceController.CHEMIN)
public class ParametresFinanceController {

    static final String CHEMIN = "/api/v1/finance/parametres";
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final LireParametresFinanceGestionnaire lecture;
    private final RemplacerParametresFinanceGestionnaire remplacement;

    public ParametresFinanceController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, LireParametresFinanceGestionnaire lecture,
                                       RemplacerParametresFinanceGestionnaire remplacement) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.remplacement = remplacement;
    }

    @GetMapping
    @Operation(operationId = "lireParametresFinance",
            summary = "Seuil d'approbation des transferts et devise de tenue ; la version est rendue en ETag")
    @ApiResponse(responseCode = "200", description = "Paramètres (version 0 et aucun seuil s'ils n'ont jamais été enregistrés)")
    public ResponseEntity<ParametresFinanceReponse> lireParametresFinance() {
        ParametresFinanceVue vue = lecture.traiter(new LireParametresFinanceRequete(contexte.locataireId())).orElseThrow();
        return ResponseEntity.ok().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(vue.version())))
                .body(new ParametresFinanceReponse(vue.seuilApprobation().orElse(null), vue.deviseTenue(), vue.version()));
    }

    @PutMapping
    @Operation(operationId = "remplacerParametresFinance",
            summary = "Remplace le seuil d'approbation des transferts et la devise de tenue (absente : inchangée), sur la version lue")
    @ApiResponse(responseCode = "204", description = "Paramètres enregistrés ; nouvelle version en ETag")
    @ApiResponse(responseCode = "400", description = "Seuil ou devise invalide, ou devise de tenue figée par un budget ou une écriture", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> remplacerParametresFinance(@Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND,
                                                                   required = true, description = "Version lue (ETag) : \"0\" la première fois")
                                                           // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                                           @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                                           @RequestBody ParametresFinanceDemande demande) {
        long version = remplacement.traiter(new RemplacerParametresFinanceCommande(contexte.locataireId(),
                VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)), new RemplacerParametresFinanceCommande.Reglages(
                Optional.ofNullable(demande.seuilApprobation()), Optional.ofNullable(demande.deviseTenue())), utilisateur.acteur())).version();
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(version))).build();
    }
}
