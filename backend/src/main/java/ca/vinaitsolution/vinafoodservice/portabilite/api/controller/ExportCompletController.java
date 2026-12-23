package ca.vinaitsolution.vinafoodservice.portabilite.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ExportDonnees;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.portabilite.api.dto.ExportDemande;
import ca.vinaitsolution.vinafoodservice.portabilite.application.commande.ExporterTenantCommande;
import ca.vinaitsolution.vinafoodservice.portabilite.application.commande.ProduireArchiveCommande;
import ca.vinaitsolution.vinafoodservice.portabilite.application.commande.gestionnaire.ExporterTenantGestionnaire;
import ca.vinaitsolution.vinafoodservice.portabilite.application.commande.gestionnaire.ProduireArchiveGestionnaire;
import ca.vinaitsolution.vinafoodservice.portabilite.application.vue.ExportAutoriseVue;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

/** Export complet du tenant (MT-09 a, ENF-027) : la demande est consignée avant l'envoi, puis l'archive est écrite en flux. */
@RestController
@RequestMapping("/api/v1/portabilite/exports")
public class ExportCompletController {

    private static final MediaType ZIP = MediaType.parseMediaType("application/zip");

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final ExporterTenantGestionnaire autorisation;
    private final ProduireArchiveGestionnaire archive;

    public ExportCompletController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, ExporterTenantGestionnaire autorisation,
                                   ProduireArchiveGestionnaire archive) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.autorisation = autorisation;
        this.archive = archive;
    }

    @PostMapping(produces = "application/zip")
    @ExportDonnees("portabilite.export-complet")
    public ResponseEntity<StreamingResponseBody> exporter(@RequestBody ExportDemande demande) {
        LocataireId locataire = contexte.locataireId();
        ExportAutoriseVue autorise = autorisation.traiter(new ExporterTenantCommande(locataire, demande.motif(), utilisateur.acteur()));
        StreamingResponseBody corps = sortie -> archive.traiter(new ProduireArchiveCommande(locataire, sortie));
        return ResponseEntity.ok().contentType(ZIP)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(autorise.fichier()).build().toString())
                .body(corps);
    }
}
