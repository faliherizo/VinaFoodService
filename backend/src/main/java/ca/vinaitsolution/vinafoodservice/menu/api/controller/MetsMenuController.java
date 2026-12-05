package ca.vinaitsolution.vinafoodservice.menu.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.FamillesMetsDemande;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.MetsReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.mappeur.CompositionMenuMappeur;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.ClasserMetsCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.ClasserMetsGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.ListerMetsRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ListerMetsGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Mets du bottin vus du menu et leurs familles d'aliments (VF-08, CA-2, CA-3), sous verrou optimiste (ADR 0040). */
@RestController
public class MetsMenuController {

    static final String METS = ReferencesMenuController.MENU + "/mets";
    static final String VERSION_LUE = "Version lue (ETag), étiquette forte : \"3\" ; \"0\" pour un mets jamais classé";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final ListerMetsGestionnaire liste;
    private final ClasserMetsGestionnaire classement;

    public MetsMenuController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, ListerMetsGestionnaire liste,
                              ClasserMetsGestionnaire classement) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.liste = liste;
        this.classement = classement;
    }

    @GetMapping(METS)
    @Operation(operationId = "listerMetsMenu", summary = "Mets du bottin, par nom, avec leurs familles d'aliments")
    public PageReponse<MetsReponse> listerMets(@RequestParam(required = false) UUID typePlatId,
                                               @RequestParam(defaultValue = "1") int page,
                                               @RequestParam(defaultValue = "" + Pagination.TAILLE_PAR_DEFAUT) int taille) {
        return CompositionMenuMappeur.mets(liste.traiter(new ListerMetsRequete(contexte.locataireId(),
                Optional.ofNullable(typePlatId).map(TypePlatId::new), new Pagination(page, taille))));
    }

    @PutMapping(METS + "/{recetteId}/familles")
    @Operation(operationId = "classerMets", summary = "Familles d'aliments d'un mets, sur la version lue")
    public ResponseEntity<Void> classerMets(@PathVariable UUID recetteId,
                                            @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                    description = VERSION_LUE)
                                            // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                            @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                            @RequestBody FamillesMetsDemande demande) {
        long version = classement.traiter(new ClasserMetsCommande(contexte.locataireId(), new RecetteId(recetteId),
                new HashSet<>(Optional.ofNullable(demande.familles()).orElse(List.of())),
                VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)), utilisateur.acteur())).version();
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(version))).build();
    }
}
