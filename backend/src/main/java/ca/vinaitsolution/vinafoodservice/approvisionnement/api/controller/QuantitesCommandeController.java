package ca.vinaitsolution.vinafoodservice.approvisionnement.api.controller;

import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.QuantiteDemande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.ModifierQuantiteCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.ModifierQuantiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

/** Quantité commandée d'une ligne, ajustée par le chef tant que la commande est en préparation (EF-36), sur la version lue. */
@RestController
public class QuantitesCommandeController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final ModifierQuantiteGestionnaire modification;

    public QuantitesCommandeController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, ModifierQuantiteGestionnaire modification) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.modification = modification;
    }

    @PutMapping(CommandesController.COMMANDE + "/lignes/{denreeId}")
    @Operation(operationId = "modifierQuantiteCommandee", summary = "Fixe la quantité commandée d'une denrée, en unités de commande")
    public ResponseEntity<Void> modifierQuantiteCommandee(@PathVariable UUID id, @PathVariable UUID denreeId,
                                                          @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND,
                                                                  required = true, description = CommandesController.VERSION_LUE)
                                                          // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                                          @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false)
                                                          String siCorrespond,
                                                          @RequestBody QuantiteDemande demande) {
        long version = modification.traiter(new ModifierQuantiteCommande(contexte.locataireId(), new CommandeId(id),
                new ModifierQuantiteCommande.Ligne(new DenreeId(denreeId), demande.quantite()),
                VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)), utilisateur.acteur())).version();
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(version))).build();
    }
}
