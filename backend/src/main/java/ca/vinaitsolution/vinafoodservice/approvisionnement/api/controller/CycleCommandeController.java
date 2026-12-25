package ca.vinaitsolution.vinafoodservice.approvisionnement.api.controller;

import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.AnnulationCommandeDemande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.AvenantDemande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.AvenantEtabliReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.AnnulerCommandeCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.ConfirmerCommandeCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.EtablirAvenantCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.RenvoyerBonCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.AnnulerCommandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.ConfirmerCommandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.EtablirAvenantGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.RenvoyerBonGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.AvenantEtabliVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Cycle de vie d'une commande envoyée (VF-92, EF-36, EF-37 ; ADR 0206) : confirmation interne de la réception du bon, annulation
 * motivée, avenant tracé et renvoi d'un bon en échec d'envoi ; chaque action exige {@code If-Match} et rend la nouvelle version en
 * {@code ETag}.
 */
@RestController
public class CycleCommandeController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final Gestionnaires gestionnaires;

    /** Gestionnaires des quatre actions (composant, l'assemblage du module ne connaissant pas l'API). */
    @Component
    public record Gestionnaires(ConfirmerCommandeGestionnaire confirmation, AnnulerCommandeGestionnaire annulation,
                                EtablirAvenantGestionnaire avenant, RenvoyerBonGestionnaire renvoi) {
    }

    public CycleCommandeController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, Gestionnaires gestionnaires) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.gestionnaires = gestionnaires;
    }

    @PostMapping(CommandesController.COMMANDE + "/confirmation")
    @Operation(operationId = "confirmerCommande",
            summary = "Consigne la confirmation, par le fournisseur, de la réception du bon envoyé, sur la version lue")
    public ResponseEntity<Void> confirmerCommande(@PathVariable UUID id,
                                                  @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                          description = CommandesController.VERSION_LUE)
                                                  // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                                  @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond) {
        return version(gestionnaires.confirmation().traiter(new ConfirmerCommandeCommande(contexte.locataireId(), new CommandeId(id),
                lue(siCorrespond), utilisateur.acteur())).version());
    }

    @PostMapping(CommandesController.COMMANDE + "/annulation")
    @Operation(operationId = "annulerCommande", summary = "Annule une commande avant sa réception, avec un motif, sur la version lue")
    public ResponseEntity<Void> annulerCommande(@PathVariable UUID id,
                                                @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                        description = CommandesController.VERSION_LUE)
                                                // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                                @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                                @RequestBody AnnulationCommandeDemande demande) {
        return version(gestionnaires.annulation().traiter(new AnnulerCommandeCommande(contexte.locataireId(), new CommandeId(id),
                Optional.ofNullable(demande.motif()), lue(siCorrespond), utilisateur.acteur())).version());
    }

    @PostMapping(CommandesController.COMMANDE + "/avenants")
    @Operation(operationId = "etablirAvenant",
            summary = "Établit un avenant au bon envoyé (nouvelles quantités, motif) et le renvoie au fournisseur, sur la version lue")
    public ResponseEntity<AvenantEtabliReponse> etablirAvenant(@PathVariable UUID id,
                                                               @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND,
                                                                       required = true, description = CommandesController.VERSION_LUE)
                                                               // Exigé par le contrat ; facultatif pour Spring : son absence est un 428 métier.
                                                               @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false)
                                                               String siCorrespond, @RequestBody AvenantDemande demande) {
        AvenantEtabliVue etabli = gestionnaires.avenant().traiter(new EtablirAvenantCommande(contexte.locataireId(), new CommandeId(id),
                demande(demande), lue(siCorrespond), utilisateur.acteur()));
        return ResponseEntity.status(HttpStatus.CREATED).header(HttpHeaders.ETAG, VersionTraducteur.etiquette(
                new VersionAgregat(etabli.version()))).body(new AvenantEtabliReponse(etabli.numero()));
    }

    @PostMapping(CommandesController.COMMANDE + "/renvoi")
    @Operation(operationId = "renvoyerBon", summary = "Renvoie le bon en échec d'envoi sur ses seuls canaux en échec, sur la version lue")
    public ResponseEntity<Void> renvoyerBon(@PathVariable UUID id,
                                            @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                    description = CommandesController.VERSION_LUE)
                                            // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                            @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond) {
        return version(gestionnaires.renvoi().traiter(new RenvoyerBonCommande(contexte.locataireId(), new CommandeId(id),
                lue(siCorrespond), utilisateur.acteur())).version());
    }

    private static EtablirAvenantCommande.Demande demande(AvenantDemande demande) {
        List<EtablirAvenantCommande.Ligne> lignes = Objects.requireNonNullElse(demande.lignes(), List.<AvenantDemande.LigneAvenantDemande>of())
                // Les éléments nuls d'une liste sont écartés à la lecture du JSON (ConfigurationCommune).
                .stream().map(ligne -> new EtablirAvenantCommande.Ligne(Optional.ofNullable(ligne.denreeId()),
                        Optional.ofNullable(ligne.quantite())))
                .toList();
        return new EtablirAvenantCommande.Demande(Optional.ofNullable(demande.motif()), lignes);
    }

    private static VersionAgregat lue(String siCorrespond) {
        return VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond));
    }

    private static ResponseEntity<Void> version(long version) {
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(version))).build();
    }
}
