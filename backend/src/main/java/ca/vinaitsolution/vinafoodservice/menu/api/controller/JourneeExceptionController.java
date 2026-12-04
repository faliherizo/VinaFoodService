package ca.vinaitsolution.vinafoodservice.menu.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.JourneeExceptionDemande;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.PrevoirJourneeExceptionCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.RetirerJourneeExceptionCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.PrevoirJourneeExceptionGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.RetirerJourneeExceptionGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

/** Journées d'exception d'un cycle, par jour du cycle (VF-07b, EF-19). */
@RestController
@RequestMapping("/api/v1/menu/cycles/{id}/exceptions/{jour}")
public class JourneeExceptionController {

    private final ContexteLocataire contexte;
    private final PrevoirJourneeExceptionGestionnaire prevision;
    private final RetirerJourneeExceptionGestionnaire retrait;

    public JourneeExceptionController(ContexteLocataire contexte, PrevoirJourneeExceptionGestionnaire prevision,
                                      RetirerJourneeExceptionGestionnaire retrait) {
        this.contexte = contexte;
        this.prevision = prevision;
        this.retrait = retrait;
    }

    @PutMapping
    public ResponseEntity<Void> prevoirJourneeException(@PathVariable UUID id, @PathVariable int jour,
                                                        @RequestBody JourneeExceptionDemande demande) {
        prevision.traiter(new PrevoirJourneeExceptionCommande(contexte.locataireId(), new CycleId(id), jour,
                Optional.ofNullable(demande.journeeThematiqueId())));
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping
    public ResponseEntity<Void> retirerJourneeException(@PathVariable UUID id, @PathVariable int jour) {
        retrait.traiter(new RetirerJourneeExceptionCommande(contexte.locataireId(), new CycleId(id), jour));
        return ResponseEntity.noContent().build();
    }
}
