package ca.vinaitsolution.vinafoodservice.identite.api.controller;

import ca.vinaitsolution.vinafoodservice.identite.api.dto.DefiSecondFacteurReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.ModesConnexionReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.SessionLocaleDemande;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.SessionLocaleReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.mappeur.IssueConnexionMappeur;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ControlerDebitCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.OuvrirSessionAnnuaireCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ControlerDebitGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.OuvrirSessionAnnuaireGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.LireModesConnexionRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.LireModesConnexionGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.ModesConnexionVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AdresseReseau;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeOrganisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/**
 * Connexion par l'annuaire LDAPS de l'organisme et modes offerts (DV-4.3, EF-30, ADR 0045). Routes publiques : on s'y connecte ;
 * même débit, même refus unique que la connexion locale. Hors réseau de l'établissement, 202 et le défi du second facteur.
 */
@RestController
@RequestMapping(ConnexionAnnuaireController.RACINE)
public class ConnexionAnnuaireController {

    public static final String RACINE = "/api/v1/connexion";

    private final ControlerDebitGestionnaire debit;
    private final OuvrirSessionAnnuaireGestionnaire ouverture;
    private final LireModesConnexionGestionnaire modes;

    public ConnexionAnnuaireController(ControlerDebitGestionnaire debit, OuvrirSessionAnnuaireGestionnaire ouverture,
                                       LireModesConnexionGestionnaire modes) {
        this.debit = debit;
        this.ouverture = ouverture;
        this.modes = modes;
    }

    @GetMapping("/modes")
    public ModesConnexionReponse modes(@RequestParam String organisation, HttpServletRequest requete) {
        CodeOrganisation code = new CodeOrganisation(organisation);
        debit.traiter(new ControlerDebitCommande(requete.getRemoteAddr(), code, Optional.empty()));
        ModesConnexionVue vue = modes.traiter(new LireModesConnexionRequete(code)).orElseThrow();
        return new ModesConnexionReponse(vue.locale(), vue.annuaire());
    }

    @PostMapping("/annuaire/sessions")
    @ApiResponse(responseCode = "201", description = "Session ouverte (réseau interne)",
            content = @Content(schema = @Schema(implementation = SessionLocaleReponse.class)))
    @ApiResponse(responseCode = "202", description = "Second facteur exigé hors réseau : défi à relever",
            content = @Content(schema = @Schema(implementation = DefiSecondFacteurReponse.class)))
    public ResponseEntity<Object> ouvrir(@RequestBody SessionLocaleDemande corps, HttpServletRequest requete) {
        CodeOrganisation organisation = new CodeOrganisation(corps.organisation());
        SujetUtilisateur identifiant = new SujetUtilisateur(corps.identifiant());
        debit.traiter(new ControlerDebitCommande(requete.getRemoteAddr(), organisation, Optional.of(identifiant)));
        return IssueConnexionMappeur.reponse(ouverture.traiter(new OuvrirSessionAnnuaireCommande(organisation, identifiant,
                new MotDePasse(corps.motDePasse()), AdresseReseau.lire(requete.getRemoteAddr()))));
    }
}
