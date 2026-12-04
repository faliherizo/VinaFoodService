package ca.vinaitsolution.vinafoodservice.tarification.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.tarification.api.dto.IdentifiantCreeReponse;
import ca.vinaitsolution.vinafoodservice.tarification.api.dto.NouveauContratDemande;
import ca.vinaitsolution.vinafoodservice.tarification.api.dto.PrixConvenuDemande;
import ca.vinaitsolution.vinafoodservice.tarification.api.traducteur.EcritureVersionneeTraducteur;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.ConvenirPrixCommande;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.CreerContratCommande;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.gestionnaire.ConvenirPrixGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.gestionnaire.CreerContratGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.IdentifiantVersionVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ContratId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Création d'un contrat (EF-43) et ajout d'un prix convenu, sur la version lue du contrat (ADR 0040) ; {@code Location} désigne la
 * fiche du contrat, {@code ETag} sa nouvelle version.
 */
@RestController
public class EditionContratController {

    private final CreerContratGestionnaire creation;
    private final ConvenirPrixGestionnaire prixConvenu;
    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;

    public EditionContratController(CreerContratGestionnaire creation, ConvenirPrixGestionnaire prixConvenu, ContexteLocataire contexte,
                                    ContexteUtilisateur utilisateur) {
        this.creation = creation;
        this.prixConvenu = prixConvenu;
        this.contexte = contexte;
        this.utilisateur = utilisateur;
    }

    @PostMapping(ContratsController.CONTRATS)
    @Operation(operationId = "creerContrat", summary = "Nouveau contrat : fournisseur, numéro unique, période, sites desservis (EF-43)")
    public ResponseEntity<IdentifiantCreeReponse> creerContrat(@RequestBody NouveauContratDemande demande) {
        ContratId id = creation.traiter(new CreerContratCommande(contexte.locataireId(), new CreerContratCommande.Saisie(
                Optional.ofNullable(demande.fournisseurId()), demande.numero(), Optional.ofNullable(demande.debut()),
                Optional.ofNullable(demande.fin()), Objects.requireNonNullElse(demande.siteIds(), List.of())), utilisateur.acteur()));
        return ResponseEntity.created(URI.create(ContratsController.CONTRATS + "/" + id.valeur()))
                .body(new IdentifiantCreeReponse(id.valeur()));
    }

    @PostMapping(ContratsController.CONTRATS + "/{id}/prix-convenus")
    @Operation(operationId = "convenirPrix", summary = "Prix convenu d'un article du fournisseur et sa tolérance, sur la version "
            + "lue du contrat (EF-43)")
    public ResponseEntity<IdentifiantCreeReponse> convenirPrix(@PathVariable UUID id,
                                                               @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND,
                                                                       required = true,
                                                                       description = EcritureVersionneeTraducteur.VERSION_LUE)
                                                               @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false)
                                                               String siCorrespond, @RequestBody PrixConvenuDemande demande) {
        IdentifiantVersionVue convenu = prixConvenu.traiter(new ConvenirPrixCommande(contexte.locataireId(), new ContratId(id),
                new ConvenirPrixCommande.Saisie(demande.codeProduit(), demande.prix(), demande.tolerance()),
                EcritureVersionneeTraducteur.versionLue(siCorrespond), utilisateur.acteur()));
        return ResponseEntity.created(URI.create(ContratsController.CONTRATS + "/" + id))
                .eTag(VersionTraducteur.etiquette(new VersionAgregat(convenu.version()))).body(new IdentifiantCreeReponse(convenu.id()));
    }
}
