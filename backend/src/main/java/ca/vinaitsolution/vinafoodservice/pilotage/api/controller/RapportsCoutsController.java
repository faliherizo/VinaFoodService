package ca.vinaitsolution.vinafoodservice.pilotage.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ExportDonnees;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.EvolutionCoutsDemande;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.EvolutionReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.RapportCoutsDemande;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.RapportCoutsReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.api.mappeur.PilotageMappeur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.ExporterRapportRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.RapportCoutsRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.EvolutionCoutsGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.ExporterRapportGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.RapportCoutsGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ExportVue;
import io.swagger.v3.oas.annotations.Operation;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RestController;

/**
 * Rapports de coûts (EF-13 à EF-16) : rapport consolidé et comparé, évolution, exports CSV et PDF. Un site hors de la portée rend
 * 404 ; les montants ne portent que sur les sites où l'utilisateur lit aussi les coûts.
 */
@RestController
public class RapportsCoutsController {

    static final String RAPPORTS = "/api/v1/pilotage/rapports/couts";

    private final ContexteLocataire contexte;
    private final Gestionnaires gestionnaires;

    /** Gestionnaires des lectures de rapports. */
    public record Gestionnaires(RapportCoutsGestionnaire rapport, EvolutionCoutsGestionnaire evolution,
                                ExporterRapportGestionnaire export) {
    }

    public RapportsCoutsController(ContexteLocataire contexte, RapportCoutsGestionnaire rapport, EvolutionCoutsGestionnaire evolution,
                                   ExporterRapportGestionnaire export) {
        this.contexte = contexte;
        this.gestionnaires = new Gestionnaires(rapport, evolution, export);
    }

    @GetMapping(RAPPORTS)
    @Operation(operationId = "produireRapportCouts", summary = "Rapport de coûts consolidé, comparé et attribué (EF-13 à EF-16)")
    public RapportCoutsReponse produire(@ParameterObject @ModelAttribute RapportCoutsDemande demande) {
        return PilotageMappeur.rapport(gestionnaires.rapport().traiter(new RapportCoutsRequete(contexte.locataireId(),
                PilotageMappeur.parametres(demande), PilotageMappeur.pagination(demande), langue())));
    }

    @GetMapping(RAPPORTS + "/evolution")
    @Operation(operationId = "lireEvolutionCouts", summary = "Évolution d'un rapport de coûts sur les dernières périodes (EF-16)")
    public EvolutionReponse evolution(@ParameterObject @ModelAttribute EvolutionCoutsDemande demande) {
        return PilotageMappeur.evolution(gestionnaires.evolution().traiter(PilotageMappeur.evolution(contexte.locataireId(), demande)));
    }

    @GetMapping(RAPPORTS + "/export.csv")
    @ExportDonnees("pilotage.rapport-couts-csv")
    @Operation(operationId = "exporterRapportCoutsCsv", summary = "Rapport de coûts entier en CSV (sans formule)")
    public ResponseEntity<byte[]> exporterCsv(@ParameterObject @ModelAttribute RapportCoutsDemande demande) {
        return fichier(exporter(demande, ExporterRapportRequete.Format.CSV));
    }

    @GetMapping(RAPPORTS + "/export.pdf")
    @ExportDonnees("pilotage.rapport-couts-pdf")
    @Operation(operationId = "exporterRapportCoutsPdf", summary = "Rapport de coûts entier en PDF balisé (PDF/UA)")
    public ResponseEntity<byte[]> exporterPdf(@ParameterObject @ModelAttribute RapportCoutsDemande demande) {
        return fichier(exporter(demande, ExporterRapportRequete.Format.PDF));
    }

    private ExportVue exporter(RapportCoutsDemande demande, ExporterRapportRequete.Format format) {
        return gestionnaires.export().traiter(new ExporterRapportRequete(contexte.locataireId(), PilotageMappeur.parametres(demande),
                format, langue()));
    }

    private static ResponseEntity<byte[]> fichier(ExportVue export) {
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(export.typeMedia()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(export.nomFichier()).build().toString())
                .body(export.contenu());
    }

    private static String langue() {
        return PilotageMappeur.langue(LocaleContextHolder.getLocale());
    }
}
