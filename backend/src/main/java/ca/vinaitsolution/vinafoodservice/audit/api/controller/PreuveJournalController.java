package ca.vinaitsolution.vinafoodservice.audit.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ExportDonnees;
import ca.vinaitsolution.vinafoodservice.audit.api.dto.ExportJournalDemande;
import ca.vinaitsolution.vinafoodservice.audit.api.dto.VerificationChaineReponse;
import ca.vinaitsolution.vinafoodservice.audit.api.mappeur.AuditMappeur;
import ca.vinaitsolution.vinafoodservice.audit.application.commande.ExporterJournalCommande;
import ca.vinaitsolution.vinafoodservice.audit.application.commande.gestionnaire.ExporterJournalGestionnaire;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.VerifierChaineRequete;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.gestionnaire.VerifierChaineGestionnaire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/** Preuve d'intégrité du journal de configuration (MT-05, règles 3 et 5 ; ENF-025) : vérification de la chaîne, export. */
@RestController
public class PreuveJournalController {

    private final ContexteLocataire contexte;
    private final VerifierChaineGestionnaire verification;
    private final ExporterJournalGestionnaire export;

    public PreuveJournalController(ContexteLocataire contexte, VerifierChaineGestionnaire verification, ExporterJournalGestionnaire export) {
        this.contexte = contexte;
        this.verification = verification;
        this.export = export;
    }

    @GetMapping(JournalConfigurationController.CHEMIN + "/verification")
    public VerificationChaineReponse verifier() {
        return verification.traiter(new VerifierChaineRequete(contexte.locataireId())).map(AuditMappeur::verification).orElseThrow();
    }

    @PostMapping(JournalConfigurationController.CHEMIN + "/exports")
    @ExportDonnees("audit.journal-configuration")
    public ResponseEntity<byte[]> exporter(@RequestBody ExportJournalDemande demande) {
        return AuditMappeur.fichier(export.traiter(new ExporterJournalCommande(contexte.locataireId(), Optional.ofNullable(demande.debut()),
                Optional.ofNullable(demande.fin()), Optional.ofNullable(demande.format()))));
    }
}
