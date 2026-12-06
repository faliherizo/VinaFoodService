package ca.vinaitsolution.vinafoodservice.approvisionnement.api.controller;

import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.CommandeDetailReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.mappeur.ApprovisionnementMappeur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.BonCommandeRequete;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.LireCommandeRequete;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire.BonCommandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire.LireCommandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.DocumentBonVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.CommandeIntrouvable;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** Lecture d'une commande et de ses lignes (version en {@code ETag}) ; bon de commande envoyé, en PDF accessible (EF-37). */
@RestController
@RequestMapping(CommandesController.CHEMIN)
public class LectureCommandeController {

    private final ContexteLocataire contexte;
    private final LireCommandeGestionnaire lecture;
    private final BonCommandeGestionnaire bon;

    public LectureCommandeController(ContexteLocataire contexte, LireCommandeGestionnaire lecture, BonCommandeGestionnaire bon) {
        this.contexte = contexte;
        this.lecture = lecture;
        this.bon = bon;
    }

    @GetMapping("/{id}")
    @Operation(operationId = "lireCommande", summary = "CommandeFournisseur et ses lignes ; la version est rendue en ETag")
    public ResponseEntity<CommandeDetailReponse> lireCommande(@PathVariable UUID id) {
        CommandeDetailReponse commande = lecture.traiter(new LireCommandeRequete(contexte.locataireId(), new CommandeId(id)))
                .map(ApprovisionnementMappeur::detail).orElseThrow(CommandeIntrouvable::new);
        return ResponseEntity.ok().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(commande.version())))
                .body(commande);
    }

    @GetMapping(value = "/{id}/bon", produces = MediaType.APPLICATION_PDF_VALUE)
    @Operation(operationId = "telechargerBonCommande", summary = "Bon de commande envoyé, en PDF accessible (fr-CA ou en-CA)")
    public ResponseEntity<byte[]> telechargerBonCommande(@PathVariable UUID id, @RequestParam(defaultValue = "fr-CA") String langue) {
        DocumentBonVue document = bon.traiter(new BonCommandeRequete(contexte.locataireId(), new CommandeId(id), langue))
                .orElseThrow(CommandeIntrouvable::new);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition
                .attachment().filename(document.numero() + ".pdf", StandardCharsets.UTF_8).build().toString()).body(document.contenu());
    }
}
