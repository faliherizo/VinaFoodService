package ca.vinaitsolution.vinafoodservice.approvisionnement.api.controller;

import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.RetourCommandeDemande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.DeciderCommandeCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.SoumettreCommandeCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.DeciderCommandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.SoumettreCommandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

/**
 * Validation d'une commande (EF-36, EF-37 ; ADR 0122) : soumission par le chef, puis validation et envoi au fournisseur, ou retour
 * commenté, par une autre personne ; chaque transition exige {@code If-Match} et rend la nouvelle version en {@code ETag}.
 */
@RestController
public class ValidationCommandeController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final SoumettreCommandeGestionnaire soumission;
    private final DeciderCommandeGestionnaire decision;

    public ValidationCommandeController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, SoumettreCommandeGestionnaire soumission,
                                        DeciderCommandeGestionnaire decision) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.soumission = soumission;
        this.decision = decision;
    }

    @PostMapping(CommandesController.COMMANDE + "/soumission")
    @Operation(operationId = "soumettreCommande", summary = "Soumet la commande à la validation, sur la version lue")
    public ResponseEntity<Void> soumettreCommande(@PathVariable UUID id,
                                                  @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                          description = CommandesController.VERSION_LUE)
                                                  // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                                  @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond) {
        return version(soumission.traiter(new SoumettreCommandeCommande(contexte.locataireId(), new CommandeId(id),
                VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)), utilisateur.acteur())).version());
    }

    @PostMapping(CommandesController.COMMANDE + "/validation")
    @Operation(operationId = "validerCommande",
            summary = "Valide une commande soumise par une autre personne et l'envoie au fournisseur, sur la version lue")
    public ResponseEntity<Void> validerCommande(@PathVariable UUID id,
                                                @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                        description = CommandesController.VERSION_LUE)
                                                // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                                @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond) {
        return decider(id, siCorrespond, DeciderCommandeCommande.Decision.validation());
    }

    @PostMapping(CommandesController.COMMANDE + "/retour")
    @Operation(operationId = "retournerCommande", summary = "Retourne une commande soumise au chef avec un commentaire, sur la version lue")
    public ResponseEntity<Void> retournerCommande(@PathVariable UUID id,
                                                  @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                          description = CommandesController.VERSION_LUE)
                                                  // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                                  @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                                  @RequestBody RetourCommandeDemande demande) {
        return decider(id, siCorrespond, DeciderCommandeCommande.Decision.retour(Optional.ofNullable(demande.commentaire())));
    }

    private ResponseEntity<Void> decider(UUID id, String siCorrespond, DeciderCommandeCommande.Decision choisie) {
        return version(decision.traiter(new DeciderCommandeCommande(contexte.locataireId(), new CommandeId(id), choisie,
                VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)), utilisateur.acteur())).version());
    }

    private static ResponseEntity<Void> version(long version) {
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(version))).build();
    }
}
