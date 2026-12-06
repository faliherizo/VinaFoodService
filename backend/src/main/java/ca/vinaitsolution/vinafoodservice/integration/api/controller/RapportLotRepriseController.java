package ca.vinaitsolution.vinafoodservice.integration.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.integration.api.mappeur.RepriseMappeur;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ExporterRapportLotRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ExporterRapportLotGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.LotRepriseIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LotRepriseId;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Rapport d'erreurs d'un lot à télécharger (EF-59) : une ligne par erreur, en CSV sans formule, dans la langue de la requête. */
@RestController
public class RapportLotRepriseController {

    private final ContexteLocataire contexte;
    private final ExporterRapportLotGestionnaire rapport;

    public RapportLotRepriseController(ContexteLocataire contexte, ExporterRapportLotGestionnaire rapport) {
        this.contexte = contexte;
        this.rapport = rapport;
    }

    @GetMapping(LotsRepriseController.LOTS + "/{id}/rapport.csv")
    @Operation(operationId = "telechargerRapportLotReprise", summary = "Rapport d'un lot en CSV (sans formule), une ligne par "
            + "erreur, dans la langue de la requête (EF-59)")
    public ResponseEntity<byte[]> telechargerRapportLotReprise(@PathVariable UUID id) {
        return RepriseMappeur.fichier(rapport.traiter(new ExporterRapportLotRequete(contexte.locataireId(), new LotRepriseId(id),
                RepriseMappeur.langue(LocaleContextHolder.getLocale()))).orElseThrow(LotRepriseIntrouvable::new));
    }
}
