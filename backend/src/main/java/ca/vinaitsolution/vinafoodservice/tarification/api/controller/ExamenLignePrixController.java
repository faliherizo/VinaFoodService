package ca.vinaitsolution.vinafoodservice.tarification.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.tarification.api.dto.RejetLigneDemande;
import ca.vinaitsolution.vinafoodservice.tarification.api.traducteur.EcritureVersionneeTraducteur;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.AccepterLignePrixCommande;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.RejeterLignePrixCommande;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.gestionnaire.AccepterLignePrixGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.gestionnaire.RejeterLignePrixGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ListePrixId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Examen d'une ligne en quarantaine (EF-09), sur la version lue de la liste (ADR 0040) : l'acceptation ajoute son prix, le rejet
 * consigne son motif ; la réponse porte la nouvelle version de la liste en {@code ETag}.
 */
@RestController
public class ExamenLignePrixController {

    static final String LIGNE = ListesPrixController.LISTES + "/{id}/lignes/{numero}";

    private final AccepterLignePrixGestionnaire acceptation;
    private final RejeterLignePrixGestionnaire rejet;
    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;

    public ExamenLignePrixController(AccepterLignePrixGestionnaire acceptation, RejeterLignePrixGestionnaire rejet,
                                     ContexteLocataire contexte, ContexteUtilisateur utilisateur) {
        this.acceptation = acceptation;
        this.rejet = rejet;
        this.contexte = contexte;
        this.utilisateur = utilisateur;
    }

    @PostMapping(LIGNE + "/acceptation")
    @Operation(operationId = "accepterLignePrix", summary = "Acceptation d'un prix en quarantaine, sur la version lue (EF-09)")
    public ResponseEntity<Void> accepterLignePrix(@PathVariable UUID id, @PathVariable int numero,
                                                  @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND,
                                                          required = true, description = EcritureVersionneeTraducteur.VERSION_LUE)
                                                  @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false)
                                                  String siCorrespond) {
        return EcritureVersionneeTraducteur.enregistree(acceptation.traiter(new AccepterLignePrixCommande(
                contexte.locataireId(), new ListePrixId(id), numero, EcritureVersionneeTraducteur.versionLue(siCorrespond),
                utilisateur.acteur())).version());
    }

    @PostMapping(LIGNE + "/rejet")
    @Operation(operationId = "rejeterLignePrix", summary = "Rejet motivé d'un prix en quarantaine, sur la version lue (EF-09)")
    public ResponseEntity<Void> rejeterLignePrix(@PathVariable UUID id, @PathVariable int numero,
                                                 @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND,
                                                         required = true, description = EcritureVersionneeTraducteur.VERSION_LUE)
                                                 @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false)
                                                 String siCorrespond, @RequestBody RejetLigneDemande demande) {
        return EcritureVersionneeTraducteur.enregistree(rejet.traiter(new RejeterLignePrixCommande(contexte.locataireId(),
                new ListePrixId(id), numero, demande.motif(), EcritureVersionneeTraducteur.versionLue(siCorrespond),
                utilisateur.acteur())).version());
    }
}
