package ca.vinaitsolution.vinafoodservice.finance.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.CommandeAFacturerReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.ControleHebdomadaireDemande;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.ControleHebdomadaireReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.ReferencesControleReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.mappeur.ControlePrixApiMappeur;
import ca.vinaitsolution.vinafoodservice.finance.api.mappeur.FinanceApiMappeur;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ControlerSemaineRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.LireCommandeAFacturerRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ReferencesControleRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ControlerSemaineGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.LireCommandeAFacturerGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ReferencesControleGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.CommandeIntrouvable;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/**
 * Contrôle hebdomadaire des prix facturés contre les prix convenus et les quantités reçues (VF-21, EF-43) : chaque ligne publie ses
 * facteurs (ADR 0104) ; la portée d'organisation filtre fournisseurs et sites (ADR 0101).
 */
@RestController
@RequestMapping(ControlePrixController.CHEMIN)
public class ControlePrixController {

    static final String CHEMIN = "/api/v1/finance/controle-prix";
    private static final String PROBLEME = "application/problem+json";

    private final ContexteLocataire contexte;
    private final ControlerSemaineGestionnaire controle;
    private final ReferencesControleGestionnaire references;
    private final LireCommandeAFacturerGestionnaire commandes;

    public ControlePrixController(ContexteLocataire contexte, ControlerSemaineGestionnaire controle, ReferencesControleGestionnaire references,
                                  LireCommandeAFacturerGestionnaire commandes) {
        this.contexte = contexte;
        this.controle = controle;
        this.references = references;
        this.commandes = commandes;
    }

    @GetMapping
    @Operation(operationId = "controlerPrixSemaine", summary = "Lignes des factures d'une semaine ISO contrôlées contre les prix convenus et "
            + "les quantités reçues, avec leurs facteurs et les indicateurs de la semaine (VF-21)")
    @ApiResponse(responseCode = "200", description = "Indicateurs et page des lignes contrôlées")
    @ApiResponse(responseCode = "400", description = "Semaine manquante ou invalide", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "Plus de 300 factures dans la semaine filtrée", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public ControleHebdomadaireReponse controlerPrixSemaine(@ParameterObject @ModelAttribute ControleHebdomadaireDemande demande) {
        return ControlePrixApiMappeur.controle(controle.traiter(new ControlerSemaineRequete(contexte.locataireId(),
                Optional.ofNullable(demande.semaine()), new ControlerSemaineRequete.Filtre(Optional.ofNullable(demande.fournisseurId()),
                Optional.ofNullable(demande.siteId()), Boolean.TRUE.equals(demande.ecartsSeulement())),
                FinanceApiMappeur.pagination(demande.page(), demande.taille()))));
    }

    @GetMapping("/references")
    @Operation(operationId = "referencesControlePrix", summary = "Périmètre, fournisseurs et sites filtrables, semaine courante et tolérances")
    @ApiResponse(responseCode = "200", description = "Références de l'écran de contrôle des prix")
    public ReferencesControleReponse referencesControlePrix() {
        return ControlePrixApiMappeur.references(references.traiter(new ReferencesControleRequete(contexte.locataireId())));
    }

    @GetMapping("/commandes/{numero}")
    @Operation(operationId = "lireCommandeAFacturer", summary = "Commande envoyée à facturer : destination, réception et articles")
    @ApiResponse(responseCode = "200", description = "Commande de la portée de saisie")
    @ApiResponse(responseCode = "404", description = "Commande inconnue, non envoyée ou hors portée", content = @Content(mediaType = PROBLEME,
            schema = @Schema(implementation = ProblemDetail.class)))
    public CommandeAFacturerReponse lireCommandeAFacturer(@PathVariable String numero) {
        return ControlePrixApiMappeur.commande(commandes.traiter(new LireCommandeAFacturerRequete(contexte.locataireId(), numero))
                .orElseThrow(CommandeIntrouvable::new));
    }
}
