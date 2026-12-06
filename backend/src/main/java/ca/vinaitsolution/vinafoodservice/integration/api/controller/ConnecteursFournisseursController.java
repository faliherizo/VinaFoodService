package ca.vinaitsolution.vinafoodservice.integration.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.ConnecteurFournisseurReponse;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.PageConnecteursDemande;
import ca.vinaitsolution.vinafoodservice.integration.api.mappeur.EchangesMappeur;
import ca.vinaitsolution.vinafoodservice.integration.api.mappeur.RepriseMappeur;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.LireConnecteurRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerConnecteursRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.LireConnecteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerConnecteursGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.ConnecteurIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FournisseurId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Connecteurs fournisseurs (VF-28, EF-09, EF-37, EF-41) : tableau de bord (dernier succès, erreurs, quarantaine) et fiche portant sa
 * version. Le secret n'est jamais transmis : seul son nom de référence dans le gestionnaire de secrets l'est.
 */
@RestController
public class ConnecteursFournisseursController {

    static final String RACINE = "/api/v1/integration";
    static final String CONNECTEUR = RACINE + "/fournisseurs/{fournisseurId}/connecteur";

    private final ContexteLocataire contexte;
    private final ListerConnecteursGestionnaire connecteurs;
    private final LireConnecteurGestionnaire connecteur;

    public ConnecteursFournisseursController(ContexteLocataire contexte, ListerConnecteursGestionnaire connecteurs,
                                             LireConnecteurGestionnaire connecteur) {
        this.contexte = contexte;
        this.connecteurs = connecteurs;
        this.connecteur = connecteur;
    }

    @GetMapping(RACINE + "/connecteurs")
    @Operation(operationId = "listerConnecteursFournisseurs", summary = "Tableau de bord des connecteurs fournisseurs : réglage, "
            + "dernier succès, erreurs et quarantaine (VF-28)")
    public PageReponse<ConnecteurFournisseurReponse> listerConnecteursFournisseurs(
            @ParameterObject @ModelAttribute PageConnecteursDemande demande) {
        return RepriseMappeur.page(connecteurs.traiter(new ListerConnecteursRequete(contexte.locataireId(),
                RepriseMappeur.pagination(demande.page(), demande.taille()))), EchangesMappeur::connecteur);
    }

    @GetMapping(CONNECTEUR)
    @Operation(operationId = "lireConnecteurFournisseur", summary = "Connecteur d'un fournisseur, sa santé et sa version (VF-28)")
    @ApiResponse(responseCode = "200", description = "Connecteur et sa version courante",
            headers = @Header(name = HttpHeaders.ETAG, description = "Version courante, à renvoyer en If-Match",
                    schema = @Schema(type = "string", example = "\"1\"")))
    public ResponseEntity<ConnecteurFournisseurReponse> lireConnecteurFournisseur(@PathVariable UUID fournisseurId) {
        return avecVersion(lu(connecteur, contexte, new FournisseurId(fournisseurId)));
    }

    /** Connecteur relu après un réglage ou pour sa fiche. @throws ConnecteurIntrouvable s'il n'a jamais été réglé */
    static ConnecteurFournisseurReponse lu(LireConnecteurGestionnaire connecteur, ContexteLocataire contexte, FournisseurId fournisseur) {
        return connecteur.traiter(new LireConnecteurRequete(contexte.locataireId(), fournisseur))
                .map(vue -> EchangesMappeur.connecteur(vue, "", "")).orElseThrow(ConnecteurIntrouvable::new);
    }

    static ResponseEntity<ConnecteurFournisseurReponse> avecVersion(ConnecteurFournisseurReponse connecteur) {
        return ResponseEntity.ok().eTag(VersionTraducteur.etiquette(new VersionAgregat(connecteur.version()))).body(connecteur);
    }
}
