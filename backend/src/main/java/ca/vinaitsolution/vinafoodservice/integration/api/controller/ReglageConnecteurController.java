package ca.vinaitsolution.vinafoodservice.integration.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.ConnecteurFournisseurDemande;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.ConnecteurFournisseurReponse;
import ca.vinaitsolution.vinafoodservice.integration.api.mappeur.EchangesMappeur;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.ReglerConnecteurCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.ReglerConnecteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.LireConnecteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FournisseurId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

/**
 * Réglage du connecteur d'un fournisseur (VF-28) sur la version lue (If-Match {@code "0"} pour un premier réglage) : stratégie,
 * adresse visant un hôte autorisé du tenant, nom de référence du secret (jamais le secret), échanges assurés, fréquence, activation.
 */
@RestController
public class ReglageConnecteurController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final ReglerConnecteurGestionnaire regler;
    private final LireConnecteurGestionnaire connecteur;

    public ReglageConnecteurController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, ReglerConnecteurGestionnaire regler,
                                       LireConnecteurGestionnaire connecteur) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.regler = regler;
        this.connecteur = connecteur;
    }

    @PutMapping(ConnecteursFournisseursController.CONNECTEUR)
    @Operation(operationId = "reglerConnecteurFournisseur", summary = "Règle le connecteur d'un fournisseur sur la version lue "
            + "(If-Match \"0\" pour le premier réglage) ; l'adresse doit viser un hôte autorisé du tenant (VF-28)")
    @ApiResponse(responseCode = "200", description = "Connecteur réglé et sa nouvelle version",
            headers = @Header(name = HttpHeaders.ETAG, description = "Nouvelle version du connecteur",
                    schema = @Schema(type = "string", example = "\"1\"")))
    public ResponseEntity<ConnecteurFournisseurReponse> reglerConnecteurFournisseur(
            @PathVariable UUID fournisseurId, @RequestBody ConnecteurFournisseurDemande demande,
            @RequestHeader(name = HttpHeaders.IF_MATCH, required = false) String siCorrespond) {
        FournisseurId fournisseur = new FournisseurId(fournisseurId);
        regler.traiter(new ReglerConnecteurCommande(contexte.locataireId(), fournisseur, EchangesMappeur.saisie(demande),
                VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)), utilisateur.acteur()));
        return ConnecteursFournisseursController.avecVersion(ConnecteursFournisseursController.lu(connecteur, contexte, fournisseur));
    }
}
