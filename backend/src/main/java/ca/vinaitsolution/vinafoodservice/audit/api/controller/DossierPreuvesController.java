package ca.vinaitsolution.vinafoodservice.audit.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ExportDonnees;
import ca.vinaitsolution.vinafoodservice.audit.api.dto.DossierPreuvesDemande;
import ca.vinaitsolution.vinafoodservice.audit.api.dto.IsolementReponse;
import ca.vinaitsolution.vinafoodservice.audit.api.mappeur.AuditMappeur;
import ca.vinaitsolution.vinafoodservice.audit.application.commande.ProduireDossierPreuvesCommande;
import ca.vinaitsolution.vinafoodservice.audit.application.commande.gestionnaire.ProduireDossierPreuvesGestionnaire;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.AttesterIsolementRequete;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.gestionnaire.AttesterIsolementGestionnaire;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.AttestationIsolementVue;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/** Preuves de vérification (MT-09 c, règles 2 et 3 ; ENF-025) : attestation d'isolement, dossier de preuves d'une période. */
@RestController
public class DossierPreuvesController {

    private final ContexteLocataire contexte;
    private final AttesterIsolementGestionnaire isolement;
    private final ProduireDossierPreuvesGestionnaire dossier;

    public DossierPreuvesController(ContexteLocataire contexte, AttesterIsolementGestionnaire isolement,
                                    ProduireDossierPreuvesGestionnaire dossier) {
        this.contexte = contexte;
        this.isolement = isolement;
        this.dossier = dossier;
    }

    @GetMapping("/api/v1/audit/isolement")
    public IsolementReponse attester() {
        return isolement.traiter(new AttesterIsolementRequete(contexte.locataireId())).map(DossierPreuvesController::reponse).orElseThrow();
    }

    @PostMapping("/api/v1/audit/preuves")
    @ExportDonnees("audit.dossier-preuves")
    public ResponseEntity<byte[]> produire(@RequestBody DossierPreuvesDemande demande) {
        return AuditMappeur.fichier(dossier.traiter(new ProduireDossierPreuvesCommande(contexte.locataireId(),
                Optional.ofNullable(demande.debut()), Optional.ofNullable(demande.fin()))));
    }

    private static IsolementReponse reponse(AttestationIsolementVue vue) {
        return new IsolementReponse(vue.estConforme(), vue.roleSansContournement(), vue.tables().stream().map(table -> new IsolementReponse
                .TableReponse(table.table(), table.rlsActive(), table.rlsForcee(), table.politique(), table.suppression())).toList(),
                vue.inspecteLe());
    }
}
