package ca.vinaitsolution.vinafoodservice.inventaire.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.ParametresInventaireDemande;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.ParametresInventaireReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.mappeur.InventaireMappeur;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.RemplacerParametresInventaireCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.RemplacerParametresInventaireGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.LireParametresInventaireRequete;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire.LireParametresInventaireGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/** Paramètres de l'inventaire du tenant (VF-11, CA-11) sous verrou optimiste (ADR 0040) : 428 sans version, 409 si dépassée. */
@RestController
public class ParametresInventaireController {

    static final String PARAMETRES = ReferencesInventaireController.INVENTAIRE + "/parametres";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final LireParametresInventaireGestionnaire lecture;
    private final RemplacerParametresInventaireGestionnaire remplacement;

    public ParametresInventaireController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                          LireParametresInventaireGestionnaire lecture,
                                          RemplacerParametresInventaireGestionnaire remplacement) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.remplacement = remplacement;
    }

    @GetMapping(PARAMETRES)
    @Operation(operationId = "lireParametresInventaire", summary = "Seuil d'écart, comptage à l'aveugle et délai d'échéance, avec leur version")
    public ResponseEntity<ParametresInventaireReponse> parametres() {
        ParametresInventaireReponse parametres = InventaireMappeur.parametres(lecture.traiter(new LireParametresInventaireRequete(contexte.locataireId())));
        return ResponseEntity.ok().eTag(VersionTraducteur.etiquette(new VersionAgregat(parametres.version()))).body(parametres);
    }

    @PutMapping(PARAMETRES)
    @Operation(operationId = "remplacerParametresInventaire", summary = "Paramètres de l'inventaire, sur la version lue")
    public ResponseEntity<Void> remplacerParametres(@Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND,
                                                            required = true, description = "Version lue (ETag) : \"3\" ; \"0\" la première fois")
                                                    // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                                    @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                                    @RequestBody ParametresInventaireDemande demande) {
        long version = remplacement.traiter(new RemplacerParametresInventaireCommande(contexte.locataireId(),
                new RemplacerParametresInventaireCommande.Reglage(Optional.ofNullable(demande.seuilEcart()),
                        Optional.ofNullable(demande.comptageAveugle()), Optional.ofNullable(demande.delaiEcheanceJours())),
                VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)), utilisateur.acteur())).version();
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(version))).build();
    }
}
