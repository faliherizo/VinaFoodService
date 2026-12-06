package ca.vinaitsolution.vinafoodservice.approvisionnement.api.controller;

import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.CanalDemande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.CanalReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.ReglerCanalCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.ReglerCanalGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.LireCanalRequete;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire.LireCanalGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.FournisseurIntrouvable;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

/**
 * Canal d'envoi des bons d'un fournisseur (EF-37) : le portail toujours, et un courriel avisé de chaque bon émis s'il est réglé ;
 * réglé pour tout le tenant, sur la version lue.
 */
@RestController
@RequestMapping(CanalFournisseurController.CHEMIN)
public class CanalFournisseurController {

    static final String CHEMIN = "/api/v1/approvisionnement/fournisseurs/{fournisseurId}/canal";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final LireCanalGestionnaire lecture;
    private final ReglerCanalGestionnaire reglage;

    public CanalFournisseurController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, LireCanalGestionnaire lecture,
                                      ReglerCanalGestionnaire reglage) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.reglage = reglage;
    }

    @GetMapping
    @Operation(operationId = "lireCanalFournisseur", summary = "Canal d'envoi des bons du fournisseur ; la version est rendue en ETag")
    public ResponseEntity<CanalReponse> lireCanalFournisseur(@PathVariable UUID fournisseurId) {
        CanalReponse canal = lecture.traiter(new LireCanalRequete(contexte.locataireId(), new FournisseurId(fournisseurId)))
                .map(vue -> new CanalReponse(vue.courriel().orElse(null), vue.version())).orElseThrow(FournisseurIntrouvable::new);
        return ResponseEntity.ok().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(canal.version()))).body(canal);
    }

    @PutMapping
    @Operation(operationId = "reglerCanalFournisseur", summary = "Règle le courriel avisé des bons du fournisseur, sur la version lue")
    public ResponseEntity<Void> reglerCanalFournisseur(@PathVariable UUID fournisseurId,
                                                       @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND,
                                                               required = true, description = "Version lue du canal (ETag de sa lecture)")
                                                       // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                                       @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false)
                                                       String siCorrespond,
                                                       @RequestBody CanalDemande demande) {
        long version = reglage.traiter(new ReglerCanalCommande(contexte.locataireId(), new FournisseurId(fournisseurId),
                Optional.ofNullable(demande.courriel()), VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)),
                utilisateur.acteur())).version();
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(version))).build();
    }
}
