package ca.vinaitsolution.vinafoodservice.menu.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.RepasDemande;
import ca.vinaitsolution.vinafoodservice.menu.api.mappeur.CompositionMenuMappeur;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.ComposerRepasCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.ComposerRepasGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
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

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Choix d'un repas d'un cycle (VF-08, CA-13, EF-18) sur la version lue du cycle (ADR 0040) ; le remplacement est tracé (EF-27). */
@RestController
public class MenusCycleController {

    static final String CYCLE = "/api/v1/menu/cycles/{id}";
    static final String VERSION_LUE = "Version lue du cycle (ETag), étiquette forte : \"3\"";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final ComposerRepasGestionnaire composition;

    public MenusCycleController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, ComposerRepasGestionnaire composition) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.composition = composition;
    }

    @PutMapping(CYCLE + "/repas")
    @Operation(operationId = "composerRepas", summary = "Choix d'un repas du cycle, dans l'ordre servi, sur la version lue du cycle")
    public ResponseEntity<Void> composerRepas(@PathVariable UUID id,
                                              @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                      description = VERSION_LUE)
                                              // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                              @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                              @RequestBody RepasDemande demande) {
        long version = composition.traiter(new ComposerRepasCommande(contexte.locataireId(), new CycleId(id),
                new ComposerRepasCommande.Repas(demande.jour(), demande.typeRepasId(), Optional.ofNullable(demande.choix()).orElse(List.of()),
                        CompositionMenuMappeur.variantesSaisies(demande.variantes())),
                Optional.ofNullable(demande.motif()), VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)),
                utilisateur.acteur())).version();
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(version))).build();
    }
}
