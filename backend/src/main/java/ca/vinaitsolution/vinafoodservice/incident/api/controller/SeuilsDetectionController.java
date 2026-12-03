package ca.vinaitsolution.vinafoodservice.incident.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.incident.api.dto.SeuilsDemande;
import ca.vinaitsolution.vinafoodservice.incident.api.dto.SeuilsReponse;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.DefinirSeuilsCommande;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.gestionnaire.DefinirSeuilsGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.application.requete.LireSeuilsRequete;
import ca.vinaitsolution.vinafoodservice.incident.application.requete.gestionnaire.LireSeuilsGestionnaire;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Seuils de détection d'accès anormal du tenant (ST-12 a, règle 1). */
@RestController
@RequestMapping("/api/v1/securite/seuils")
public class SeuilsDetectionController {

    private final ContexteLocataire contexte;
    private final LireSeuilsGestionnaire lecture;
    private final DefinirSeuilsGestionnaire definition;

    public SeuilsDetectionController(ContexteLocataire contexte, LireSeuilsGestionnaire lecture, DefinirSeuilsGestionnaire definition) {
        this.contexte = contexte;
        this.lecture = lecture;
        this.definition = definition;
    }

    @GetMapping
    public SeuilsReponse lire() {
        return lecture.traiter(new LireSeuilsRequete(contexte.locataireId())).map(vue -> new SeuilsReponse(vue.seuil(), vue.fenetreMinutes(),
                vue.estParDefaut())).orElseThrow();
    }

    @PostMapping
    public ResponseEntity<Void> definir(@RequestBody SeuilsDemande demande) {
        definition.traiter(new DefinirSeuilsCommande(contexte.locataireId(), demande.seuil(), demande.fenetreMinutes()));
        return ResponseEntity.noContent().build();
    }
}
