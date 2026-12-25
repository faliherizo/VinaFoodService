package ca.vinaitsolution.vinafoodservice.menu.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.RetourDemande;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.DeciderCycleCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.SoumettreCycleCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.DeciderCycleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.SoumettreCycleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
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

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Validation d'un cycle par la gestion de contrats (VF-08, CA-15 à CA-17 ; ADR 0120) : soumission, puis approbation ou retour par
 * une autre personne (commentaires par cellule, VF-90) ; chaque transition exige {@code If-Match} et rend la nouvelle version en
 * {@code ETag}.
 */
@RestController
public class ValidationCycleController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final SoumettreCycleGestionnaire soumission;
    private final DeciderCycleGestionnaire decision;

    public ValidationCycleController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, SoumettreCycleGestionnaire soumission,
                                     DeciderCycleGestionnaire decision) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.soumission = soumission;
        this.decision = decision;
    }

    @PostMapping(MenusCycleController.CYCLE + "/soumission")
    @Operation(operationId = "soumettreCycle", summary = "Soumet le cycle à la validation, sur la version lue")
    public ResponseEntity<Void> soumettre(@PathVariable UUID id,
                                          @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                  description = MenusCycleController.VERSION_LUE)
                                          // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                          @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond) {
        return version(soumission.traiter(new SoumettreCycleCommande(contexte.locataireId(), new CycleId(id),
                VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)), utilisateur.acteur())).version());
    }

    @PostMapping(MenusCycleController.CYCLE + "/approbation")
    @Operation(operationId = "approuverCycle", summary = "Approuve un cycle soumis par une autre personne, sur la version lue")
    public ResponseEntity<Void> approuver(@PathVariable UUID id,
                                          @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                  description = MenusCycleController.VERSION_LUE)
                                          // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                          @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond) {
        return decider(id, siCorrespond, DeciderCycleCommande.Decision.approbation());
    }

    @PostMapping(MenusCycleController.CYCLE + "/retour")
    @Operation(operationId = "retournerCycle",
            summary = "Retourne un cycle soumis avec un commentaire général ou par cellule (au moins l'un des deux), sur la version lue")
    public ResponseEntity<Void> retourner(@PathVariable UUID id,
                                          @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                  description = MenusCycleController.VERSION_LUE)
                                          // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                          @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                          @RequestBody RetourDemande demande) {
        return decider(id, siCorrespond, DeciderCycleCommande.Decision.retour(Optional.ofNullable(demande.commentaire()),
                Optional.ofNullable(demande.commentaires()).orElse(List.of()).stream()
                        // Un élément nul est écarté à la lecture du corps (ConfigurationCommune.elementsNulsIgnores).
                        .map(cellule -> new DeciderCycleCommande.CelluleSaisie(cellule.jour(), cellule.typeRepasId(), cellule.commentaire()))
                        .toList()));
    }

    private ResponseEntity<Void> decider(UUID id, String siCorrespond, DeciderCycleCommande.Decision choisie) {
        return version(decision.traiter(new DeciderCycleCommande(contexte.locataireId(), new CycleId(id), choisie,
                VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)), utilisateur.acteur())).version());
    }

    private static ResponseEntity<Void> version(long version) {
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(version))).build();
    }
}
