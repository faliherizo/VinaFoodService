package ca.vinaitsolution.vinafoodservice.integration.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.LotRepriseReponse;
import ca.vinaitsolution.vinafoodservice.integration.api.mappeur.RepriseMappeur;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.ValiderLotCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.ValiderLotGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.LireLotGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LotRepriseId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.time.LocalDate;
import java.util.Optional;

/**
 * Dépôt d'un lot de reprise (EF-59) : corps brut {@code text/csv} selon le gabarit du type, validé ligne par ligne sans rien écrire
 * dans les modules cibles. Le corps n'est lu que jusqu'à la taille admise plus un octet : un fichier plus gros est refusé par le
 * lecteur sans être chargé en mémoire.
 */
@RestController
public class DepotLotRepriseController {

    static final String CSV = "text/csv";
    /** Taille admise par le lecteur de fichiers (1 Mio), plus un octet pour qu'il refuse un fichier plus gros. */
    static final int OCTETS_LUS = 1_048_576 + 1;

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final ValiderLotGestionnaire valider;
    private final LireLotGestionnaire lot;

    public DepotLotRepriseController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, ValiderLotGestionnaire valider,
                                     LireLotGestionnaire lot) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.valider = valider;
        this.lot = lot;
    }

    @PostMapping(path = LotsRepriseController.LOTS, consumes = CSV)
    @Operation(operationId = "validerLotReprise", summary = "Dépose un fichier CSV selon le gabarit du type et le valide ligne par "
            + "ligne sans rien écrire ; le lot et son rapport sont conservés (EF-59)")
    @ApiResponse(responseCode = "201", description = "Lot validé, avec ou sans lignes rejetées",
            headers = @Header(name = HttpHeaders.ETAG, description = "Version du lot, à renvoyer en If-Match pour l'appliquer",
                    schema = @Schema(type = "string", example = "\"0\"")))
    public ResponseEntity<LotRepriseReponse> validerLotReprise(@RequestParam(required = false) String type,
                                                               @RequestParam(required = false) Boolean activer,
                                                               @Parameter(description = "Date d'ouverture des données reprises "
                                                                       + "(types qui l'acceptent), AAAA-MM-JJ ; absente : le jour de "
                                                                       + "l'application ; ni future ni dans une période close")
                                                               @RequestParam(required = false) LocalDate dateOuverture,
                                                               InputStream corps) throws IOException {
        LotRepriseId id = valider.traiter(new ValiderLotCommande(contexte.locataireId(), new ValiderLotCommande.Depot(
                Optional.ofNullable(type), Boolean.TRUE.equals(activer), Optional.ofNullable(dateOuverture),
                corps.readNBytes(OCTETS_LUS)), utilisateur.acteur()));
        return RepriseMappeur.avecVersion(ResponseEntity.created(URI.create(LotsRepriseController.LOTS + "/" + id.valeur())),
                RepriseMappeur.lu(lot, contexte.locataireId(), id));
    }
}
