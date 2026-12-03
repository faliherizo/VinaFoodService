package ca.vinaitsolution.vinafoodservice.incident.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.incident.api.dto.RapportDemande;
import ca.vinaitsolution.vinafoodservice.incident.api.dto.RubriquesDemande;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.CloreEvenementCommande;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.CompleterRubriquesCommande;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.gestionnaire.CloreEvenementGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.gestionnaire.CompleterRubriquesGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.application.vue.RapportVue;
import ca.vinaitsolution.vinafoodservice.incident.application.vue.RubriquesVue;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Suivi d'un événement de sécurité (ST-12 a, règle 4) : rubriques complétées, clôture par le rapport post-événement. */
@RestController
@RequestMapping("/api/v1/securite/evenements/{id}")
public class SuiviEvenementController {

    private final ContexteLocataire contexte;
    private final CompleterRubriquesGestionnaire completion;
    private final CloreEvenementGestionnaire cloture;

    public SuiviEvenementController(ContexteLocataire contexte, CompleterRubriquesGestionnaire completion, CloreEvenementGestionnaire cloture) {
        this.contexte = contexte;
        this.completion = completion;
        this.cloture = cloture;
    }

    @PostMapping("/rubriques")
    public ResponseEntity<Void> completer(@PathVariable UUID id, @RequestBody RubriquesDemande r) {
        completion.traiter(new CompleterRubriquesCommande(contexte.locataireId(), id, new RubriquesVue(r.renseignementsVises(), r.circonstances(),
                r.periodeDebut(), r.periodeFin(), r.priseConnaissance(), r.personnesConcernees(), r.personnesAuQuebec(), r.mesures())));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/cloture")
    public ResponseEntity<Void> clore(@PathVariable UUID id, @RequestBody RapportDemande rapport) {
        cloture.traiter(new CloreEvenementCommande(contexte.locataireId(), id, new RapportVue(rapport.causes(), rapport.actions(),
                rapport.mesuresPreventives())));
        return ResponseEntity.noContent().build();
    }
}
