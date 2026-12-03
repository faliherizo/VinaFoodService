package ca.vinaitsolution.vinafoodservice.retention.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.retention.api.dto.CategorieReponse;
import ca.vinaitsolution.vinafoodservice.retention.api.dto.DureesDemande;
import ca.vinaitsolution.vinafoodservice.retention.api.dto.DureesReponse;
import ca.vinaitsolution.vinafoodservice.retention.application.commande.DefinirDureesCommande;
import ca.vinaitsolution.vinafoodservice.retention.application.commande.gestionnaire.DefinirDureesGestionnaire;
import ca.vinaitsolution.vinafoodservice.retention.application.requete.LireDureesRequete;
import ca.vinaitsolution.vinafoodservice.retention.application.requete.gestionnaire.LireDureesGestionnaire;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/** Durées actives et d'archivage du tenant par catégorie (MT-08 b, règle 1 ; MT-08 c, règle 2). */
@RestController
@RequestMapping("/api/v1/retention/politique")
public class DureesRetentionController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final LireDureesGestionnaire lecture;
    private final DefinirDureesGestionnaire definition;

    public DureesRetentionController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, LireDureesGestionnaire lecture,
                                        DefinirDureesGestionnaire definition) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.definition = definition;
    }

    @GetMapping
    public DureesReponse lire() {
        return lecture.traiter(new LireDureesRequete(contexte.locataireId())).map(vue -> new DureesReponse(vue.durees(), vue.archivages(),
                vue.categories().stream().map(c -> new CategorieReponse(c.nom(), c.famille(), c.estProtegee(), c.bornes().minimum(),
                        c.bornes().maximum())).toList(), vue.archivage().minimum(), vue.archivage().maximum())).orElseThrow();
    }

    /** Une durée nulle est transmise telle quelle : le gestionnaire la refuse sur son champ. */
    @PostMapping
    public ResponseEntity<Void> definir(@RequestBody DureesDemande demande) {
        Map<String, Integer> durees = new HashMap<>(Objects.requireNonNullElse(demande.durees(), Map.of()));
        Map<String, Integer> archivages = new HashMap<>(Objects.requireNonNullElse(demande.archivages(), Map.of()));
        definition.traiter(new DefinirDureesCommande(contexte.locataireId(), durees, archivages, utilisateur.acteur()));
        return ResponseEntity.noContent().build();
    }
}
