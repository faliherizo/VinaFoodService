package ca.vinaitsolution.vinafoodservice.catalogue.api.controller;

import ca.vinaitsolution.vinafoodservice.catalogue.api.dto.ModificationDenreeDemande;
import ca.vinaitsolution.vinafoodservice.catalogue.api.mappeur.SaisieDenreeMappeur;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.ModifierDenreeCommande;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.RetirerDenreeCommande;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.gestionnaire.ModifierDenreeGestionnaire;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.gestionnaire.RetirerDenreeGestionnaire;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

/**
 * Fiche d'une denrée (EF-29) sous verrou optimiste (ADR 0040) : modification et retrait exigent {@code If-Match} ; 428 sans
 * version, 409 si elle est dépassée ; la réponse porte la nouvelle version en {@code ETag}.
 */
@RestController
public class EditionDenreeController {

    static final String DENREE = DenreesController.DENREES + "/{id}";
    static final String VERSION_LUE = "Version lue (ETag), étiquette forte : \"3\"";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final ModifierDenreeGestionnaire modification;
    private final RetirerDenreeGestionnaire retrait;

    public EditionDenreeController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, ModifierDenreeGestionnaire modification,
                                   RetirerDenreeGestionnaire retrait) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.modification = modification;
        this.retrait = retrait;
    }

    @PutMapping(DENREE)
    @Operation(operationId = "modifierDenree", summary = "Code, nom, catégorie et allergènes d'une denrée, sur la version lue (EF-29)")
    public ResponseEntity<Void> modifierDenree(@PathVariable UUID id,
                                               @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                       description = VERSION_LUE)
                                               // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                               @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                               @RequestBody ModificationDenreeDemande demande) {
        VersionAgregat nouvelle = modification.traiter(new ModifierDenreeCommande(contexte.locataireId(), new DenreeId(id),
                SaisieDenreeMappeur.fiche(demande), versionLue(siCorrespond), utilisateur.acteur()));
        return enregistree(nouvelle);
    }

    @PostMapping(DENREE + "/retrait")
    @Operation(operationId = "retirerDenree", summary = "Retrait d'une denrée du catalogue, sur la version lue (EF-29)")
    public ResponseEntity<Void> retirerDenree(@PathVariable UUID id,
                                              @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                      description = VERSION_LUE)
                                              @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond) {
        return enregistree(retrait.traiter(new RetirerDenreeCommande(contexte.locataireId(), new DenreeId(id), versionLue(siCorrespond),
                utilisateur.acteur())));
    }

    static VersionAgregat versionLue(String siCorrespond) {
        return VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond));
    }

    static ResponseEntity<Void> enregistree(VersionAgregat nouvelle) {
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(nouvelle)).build();
    }
}
