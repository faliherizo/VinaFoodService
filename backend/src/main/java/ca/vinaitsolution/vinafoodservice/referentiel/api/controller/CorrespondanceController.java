package ca.vinaitsolution.vinafoodservice.referentiel.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.referentiel.api.dto.CorrespondanceReponse;
import ca.vinaitsolution.vinafoodservice.referentiel.api.dto.IdentifiantCreeReponse;
import ca.vinaitsolution.vinafoodservice.referentiel.api.dto.NouvelleCorrespondanceDemande;
import ca.vinaitsolution.vinafoodservice.referentiel.api.mappeur.CatalogueMappeur;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.CreerCorrespondanceCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.CreerCorrespondanceGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.requete.ListerCorrespondancesRequete;
import ca.vinaitsolution.vinafoodservice.referentiel.application.requete.gestionnaire.ListerCorrespondancesGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CatalogueId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CorrespondanceId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.ValeurCatalogueId;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/** Correspondances de codes source d'un catalogue (MT-04) : liste paginée (historique compris) et création. */
@RestController
@RequestMapping(CorrespondanceController.CHEMIN)
public class CorrespondanceController {

    static final String CHEMIN = "/api/v1/referentiels/catalogues/{id}/correspondances";
    static final String VALEUR_REQUISE = "referentiel.correspondance.valeur-requise";

    private final ContexteLocataire contexte;
    private final CreerCorrespondanceGestionnaire creation;
    private final ListerCorrespondancesGestionnaire liste;

    public CorrespondanceController(ContexteLocataire contexte, CreerCorrespondanceGestionnaire creation,
                                    ListerCorrespondancesGestionnaire liste) {
        this.contexte = contexte;
        this.creation = creation;
        this.liste = liste;
    }

    @GetMapping
    public PageReponse<CorrespondanceReponse> lister(
            @PathVariable UUID id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate enVigueurLe,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "" + Pagination.TAILLE_PAR_DEFAUT) int taille) {
        return CatalogueMappeur.correspondances(liste.traiter(new ListerCorrespondancesRequete(contexte.locataireId(),
                new CatalogueId(id), Optional.ofNullable(enVigueurLe), new Pagination(page, taille))));
    }

    @PostMapping
    public ResponseEntity<IdentifiantCreeReponse> creer(@PathVariable UUID id,
                                                        @RequestBody NouvelleCorrespondanceDemande demande) {
        UUID valeur = Optional.ofNullable(demande.valeurId())
                .orElseThrow(() -> ValidationEchouee.surLeChamp("valeurId", VALEUR_REQUISE));
        CorrespondanceId correspondance = creation.traiter(new CreerCorrespondanceCommande(contexte.locataireId(),
                new CatalogueId(id), demande.systemeSource(), demande.codeSource(), new ValeurCatalogueId(valeur),
                Optional.ofNullable(demande.effetDu())));
        return ResponseEntity.created(URI.create(CatalogueController.CHEMIN + "/" + id + "/correspondances/"
                + correspondance.valeur())).body(new IdentifiantCreeReponse(correspondance.valeur()));
    }
}
