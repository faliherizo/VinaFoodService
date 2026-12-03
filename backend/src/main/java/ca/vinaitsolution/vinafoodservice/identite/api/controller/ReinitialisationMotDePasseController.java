package ca.vinaitsolution.vinafoodservice.identite.api.controller;

import ca.vinaitsolution.vinafoodservice.identite.api.dto.NouveauMotDePasseDemande;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.ReinitialisationDemande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ControlerDebitCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.DefinirMotDePasseCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.DemanderReinitialisationCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ControlerDebitGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.DefinirMotDePasseGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.DemanderReinitialisationGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeOrganisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.JetonReinitialisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/**
 * Réinitialisation en libre-service (DV-4.6, DV-4.7, VM-02) : demande d'un lien (202 toujours) et définition du mot de passe par le
 * jeton du lien. Routes publiques, débit limité par origine réseau et par organisation (429).
 */
@RestController
@RequestMapping(ConnexionLocaleController.RACINE)
public class ReinitialisationMotDePasseController {

    private final ControlerDebitGestionnaire debit;
    private final DemanderReinitialisationGestionnaire demande;
    private final DefinirMotDePasseGestionnaire definition;

    public ReinitialisationMotDePasseController(ControlerDebitGestionnaire debit, DemanderReinitialisationGestionnaire demande,
                                                DefinirMotDePasseGestionnaire definition) {
        this.debit = debit;
        this.demande = demande;
        this.definition = definition;
    }

    @PostMapping("/reinitialisations")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void demander(@RequestBody ReinitialisationDemande corps, HttpServletRequest requete) {
        CodeOrganisation organisation = new CodeOrganisation(corps.organisation());
        SujetUtilisateur identifiant = new SujetUtilisateur(corps.identifiant());
        debit.traiter(new ControlerDebitCommande(requete.getRemoteAddr(), organisation, Optional.of(identifiant)));
        demande.traiter(new DemanderReinitialisationCommande(organisation, identifiant));
    }

    @PostMapping("/mot-de-passe")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void definir(@RequestBody NouveauMotDePasseDemande corps, HttpServletRequest requete) {
        CodeOrganisation organisation = new CodeOrganisation(corps.organisation());
        debit.traiter(new ControlerDebitCommande(requete.getRemoteAddr(), organisation, Optional.empty()));
        definition.traiter(new DefinirMotDePasseCommande(organisation, new JetonReinitialisation(corps.jeton()),
                new MotDePasse(corps.motDePasse())));
    }
}
