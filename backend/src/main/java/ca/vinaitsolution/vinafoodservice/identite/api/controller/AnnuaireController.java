package ca.vinaitsolution.vinafoodservice.identite.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.ParametresAnnuaireDemande;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.ParametresAnnuaireReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.mappeur.AnnuaireMappeur;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ConfigurerAnnuaireCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ConfigurerAnnuaireGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.LireParametresAnnuaireRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.LireParametresAnnuaireGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/**
 * Annuaire de l'organisme (DV-4.3, ADR 0045). Les paramètres sont sous le verrou optimiste
 * commun (ADR 0040) : la lecture rend {@code ETag}, la modification exige {@code If-Match}. Le secret du compte de service n'est
 * jamais ni lu ni écrit ici.
 */
@RestController
@RequestMapping(AnnuaireController.CHEMIN)
public class AnnuaireController {

    static final String CHEMIN = RoleController.ACCES + "/annuaire";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final LireParametresAnnuaireGestionnaire lecture;
    private final ConfigurerAnnuaireGestionnaire configuration;

    public AnnuaireController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, LireParametresAnnuaireGestionnaire lecture,
                              ConfigurerAnnuaireGestionnaire configuration) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.configuration = configuration;
    }

    @GetMapping
    @Operation(operationId = "lireParametresAnnuaire")
    public ResponseEntity<ParametresAnnuaireReponse> lire() {
        ParametresAnnuaireReponse reponse = AnnuaireMappeur.parametres(lecture
                .traiter(new LireParametresAnnuaireRequete(contexte.locataireId())).orElseThrow());
        return ResponseEntity.ok().eTag(VersionTraducteur.etiquette(new VersionAgregat(reponse.version()))).body(reponse);
    }

    @PutMapping
    @Operation(operationId = "configurerAnnuaire", summary = "Annuaire de l'organisme, sur la version lue (If-Match)")
    public ResponseEntity<Void> configurer(@Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                   description = "Version lue (ETag), étiquette forte : \"3\"")
                                           // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                           @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                           @RequestBody ParametresAnnuaireDemande demande) {
        VersionAgregat versionLue = VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond));
        VersionAgregat nouvelle = configuration.traiter(new ConfigurerAnnuaireCommande(contexte.locataireId(),
                demande.estActif(), new ConfigurerAnnuaireCommande.Champs(demande.url(), demande.baseRecherche(),
                demande.attributIdentifiant(), demande.baseGroupes(), demande.compteService(), demande.certificatAutorite()),
                versionLue, utilisateur.acteur()));
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(nouvelle)).build();
    }
}
