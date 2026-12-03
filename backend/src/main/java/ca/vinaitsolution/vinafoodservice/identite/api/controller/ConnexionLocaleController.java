package ca.vinaitsolution.vinafoodservice.identite.api.controller;

import ca.vinaitsolution.vinafoodservice.identite.api.dto.ReglesMotDePasseReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.SessionLocaleDemande;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.SessionLocaleReponse;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ControlerDebitCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.OuvrirSessionLocaleCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ControlerDebitGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.OuvrirSessionLocaleGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.LirePolitiqueMotDePasseRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.LirePolitiqueMotDePasseGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.DefiSecondFacteurReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.mappeur.IssueConnexionMappeur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AdresseReseau;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.ResponseEntity;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeOrganisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/**
 * Connexion par compte local (DV-4.3, DV-4.5, VM-02). Routes publiques : on s'y connecte ; chaque refus est une réponse unique qui ne
 * révèle ni l'existence d'un compte ni celle d'une organisation. Le débit est limité par origine réseau et par organisation (429).
 */
@RestController
@RequestMapping(ConnexionLocaleController.RACINE)
public class ConnexionLocaleController {

    public static final String RACINE = "/api/v1/connexion/locale";

    private final ControlerDebitGestionnaire debit;
    private final OuvrirSessionLocaleGestionnaire ouverture;
    private final LirePolitiqueMotDePasseGestionnaire politique;

    public ConnexionLocaleController(ControlerDebitGestionnaire debit, OuvrirSessionLocaleGestionnaire ouverture,
                                     LirePolitiqueMotDePasseGestionnaire politique) {
        this.debit = debit;
        this.ouverture = ouverture;
        this.politique = politique;
    }

    @PostMapping("/sessions")
    @ApiResponse(responseCode = "201", description = "Session ouverte (réseau interne)",
            content = @Content(schema = @Schema(implementation = SessionLocaleReponse.class)))
    @ApiResponse(responseCode = "202", description = "Second facteur exigé hors réseau : défi à relever (ADR 0045)",
            content = @Content(schema = @Schema(implementation = DefiSecondFacteurReponse.class)))
    public ResponseEntity<Object> ouvrir(@RequestBody SessionLocaleDemande corps, HttpServletRequest requete) {
        CodeOrganisation organisation = new CodeOrganisation(corps.organisation());
        SujetUtilisateur identifiant = new SujetUtilisateur(corps.identifiant());
        debit.traiter(new ControlerDebitCommande(requete.getRemoteAddr(), organisation, Optional.of(identifiant)));
        return IssueConnexionMappeur.reponse(ouverture.traiter(new OuvrirSessionLocaleCommande(organisation, identifiant,
                new MotDePasse(corps.motDePasse()), AdresseReseau.lire(requete.getRemoteAddr()))));
    }

    @GetMapping("/politique")
    public ReglesMotDePasseReponse politique(@RequestParam String organisation, HttpServletRequest requete) {
        CodeOrganisation code = new CodeOrganisation(organisation);
        debit.traiter(new ControlerDebitCommande(requete.getRemoteAddr(), code, Optional.empty()));
        return new ReglesMotDePasseReponse(politique.traiter(new LirePolitiqueMotDePasseRequete(code)).orElseThrow().longueurMinimale());
    }
}
