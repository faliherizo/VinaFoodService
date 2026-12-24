package ca.vinaitsolution.vinafoodservice.cout.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.cout.api.dto.BornesDemande;
import ca.vinaitsolution.vinafoodservice.cout.api.dto.BornesReponse;
import ca.vinaitsolution.vinafoodservice.cout.api.mappeur.CoutMappeur;
import ca.vinaitsolution.vinafoodservice.cout.application.commande.RemplacerBornesCommande;
import ca.vinaitsolution.vinafoodservice.cout.application.commande.gestionnaire.RemplacerBornesGestionnaire;
import ca.vinaitsolution.vinafoodservice.cout.application.requete.ListerBornesRequete;
import ca.vinaitsolution.vinafoodservice.cout.application.requete.gestionnaire.ListerBornesGestionnaire;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.TypePlatId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Bornes d'intervalle de coût par type de plat (EF-12) sous verrou optimiste (ADR 0040) : le remplacement exige {@code If-Match}
 * ({@code "0"} pour un type jamais borné) ; 428 sans version, 409 si elle est dépassée ; la nouvelle version est rendue en
 * {@code ETag}.
 */
@RestController
public class IntervallesCoutController {

    static final String INTERVALLES = CoutRecettesController.COUTS + "/intervalles";
    static final String VERSION_LUE = "Version lue (ETag), étiquette forte : \"3\" ; \"0\" pour un type de plat jamais borné";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final ListerBornesGestionnaire liste;
    private final RemplacerBornesGestionnaire remplacement;

    public IntervallesCoutController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, ListerBornesGestionnaire liste,
                                     RemplacerBornesGestionnaire remplacement) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.liste = liste;
        this.remplacement = remplacement;
    }

    @GetMapping(INTERVALLES)
    @ReferentielBorne
    @Operation(operationId = "listerBornesIntervalles", summary = "Bornes du coût par portion des types de plat bornés (EF-12), dans la devise de tenue du tenant")
    public List<BornesReponse> listerBornes() {
        return CoutMappeur.bornes(liste.traiter(new ListerBornesRequete(contexte.locataireId())));
    }

    @PutMapping(INTERVALLES + "/{typePlatId}")
    @Operation(operationId = "remplacerBornesIntervalle", summary = "Bornes du coût par portion d'un type de plat, sur la version lue")
    public ResponseEntity<Void> remplacerBornes(@PathVariable UUID typePlatId,
                                                @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                        description = VERSION_LUE)
                                                // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                                @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                                @RequestBody BornesDemande demande) {
        long version = remplacement.traiter(new RemplacerBornesCommande(contexte.locataireId(), new TypePlatId(typePlatId),
                new RemplacerBornesCommande.Saisie(Optional.ofNullable(demande.borneBasse()), Optional.ofNullable(demande.borneHaute())),
                VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)), utilisateur.acteur())).version();
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(version))).build();
    }
}
