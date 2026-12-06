package ca.vinaitsolution.vinafoodservice.integration.api.controller;

import ca.vinaitsolution.vinafoodservice.integration.api.dto.AvisLivraisonRecuReponse;
import ca.vinaitsolution.vinafoodservice.integration.api.mappeur.EchangesMappeur;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.RecevoirAvisCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.RecevoirAvisGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.SignatureAvisVue;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;

/**
 * Route entrante des avis de livraison (EF-41, ADR 0158) : ouverte sans jeton d'utilisateur mais authentifiée par fournisseur, par une
 * signature HMAC-SHA256 du corps et de l'horodatage, avec le secret du connecteur ; horodatage à cinq minutes près (anti-rejeu),
 * corps borné et schéma strict. Toute erreur d'authentification rend une seule réponse 401, sans dire laquelle (refus par défaut).
 */
@RestController
public class ReceptionAvisLivraisonController {

    /** Lu au plus un octet au-delà de la taille admise, pour refuser un corps trop long sans le lire en entier. */
    static final int LECTURE_MAXIMALE = 262_145;
    static final String LOCATAIRE = "X-Vinafood-Locataire";
    static final String FOURNISSEUR = "X-Vinafood-Fournisseur";
    static final String HORODATAGE = "X-Vinafood-Horodatage";
    static final String SIGNATURE = "X-Vinafood-Signature";

    private final RecevoirAvisGestionnaire recevoir;

    public ReceptionAvisLivraisonController(RecevoirAvisGestionnaire recevoir) {
        this.recevoir = recevoir;
    }

    @PostMapping(path = AvisLivraisonController.AVIS, consumes = MediaType.APPLICATION_JSON_VALUE)
    @SecurityRequirements
    @Operation(operationId = "recevoirAvisLivraison", summary = "Reçoit l'avis de livraison d'un fournisseur, signé HMAC-SHA256 "
            + "(horodatage + \".\" + corps), le rattache à sa commande et le compare (EF-41)",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(type = "object", description = "numeroAvis, "
                    + "numeroCommande, livraisonPrevue (facultatif), lignes[codeProduit, quantite, remplace (facultatif)]"))))
    @ApiResponse(responseCode = "200", description = "Avis reçu (ou déjà reçu) et comparé à sa commande")
    @ApiResponse(responseCode = "401", description = "Signature, horodatage, fournisseur ou tenant refusé")
    public AvisLivraisonRecuReponse recevoirAvisLivraison(
            @Parameter(description = "Tenant destinataire") @RequestHeader(name = LOCATAIRE, required = false) String locataire,
            @Parameter(description = "Fournisseur émetteur") @RequestHeader(name = FOURNISSEUR, required = false) String fournisseur,
            @Parameter(description = "Secondes depuis l'époque Unix") @RequestHeader(name = HORODATAGE, required = false)
            String horodatage,
            HttpServletRequest requete) throws IOException {
        byte[] corps;
        try (InputStream flux = requete.getInputStream()) {
            corps = flux.readNBytes(LECTURE_MAXIMALE);
        }
        SignatureAvisVue entetes = new SignatureAvisVue(Optional.ofNullable(fournisseur), Optional.ofNullable(horodatage),
                Optional.ofNullable(requete.getHeader(SIGNATURE)));
        return EchangesMappeur.recu(recevoir.traiter(new RecevoirAvisCommande(Optional.ofNullable(locataire), entetes, corps)));
    }
}
