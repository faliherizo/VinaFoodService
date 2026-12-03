package ca.vinaitsolution.vinafoodservice.referentiel.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.referentiel.api.dto.IdentifiantCreeReponse;
import ca.vinaitsolution.vinafoodservice.referentiel.api.dto.ModificationValeurCatalogueDemande;
import ca.vinaitsolution.vinafoodservice.referentiel.api.dto.NouvelleValeurCatalogueDemande;
import ca.vinaitsolution.vinafoodservice.referentiel.api.dto.ValeurCatalogueReponse;
import ca.vinaitsolution.vinafoodservice.referentiel.api.mappeur.CatalogueMappeur;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.CreerValeurCatalogueCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.ModifierValeurCatalogueCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.CreerValeurCatalogueGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.ModifierValeurCatalogueGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.requete.ListerValeursCatalogueRequete;
import ca.vinaitsolution.vinafoodservice.referentiel.application.requete.gestionnaire.ListerValeursCatalogueGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CatalogueId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.ValeurCatalogueId;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Valeurs d'un catalogue (MT-04) : liste paginée (historique ou en vigueur à une date), ajout, modification. */
@RestController
@RequestMapping(ValeurCatalogueController.CHEMIN)
public class ValeurCatalogueController {

    static final String CHEMIN = "/api/v1/referentiels/catalogues/{id}/valeurs";

    private final ContexteLocataire contexte;
    private final CreerValeurCatalogueGestionnaire creation;
    private final ModifierValeurCatalogueGestionnaire modification;
    private final ListerValeursCatalogueGestionnaire liste;

    public ValeurCatalogueController(ContexteLocataire contexte, CreerValeurCatalogueGestionnaire creation,
                                     ModifierValeurCatalogueGestionnaire modification,
                                     ListerValeursCatalogueGestionnaire liste) {
        this.contexte = contexte;
        this.creation = creation;
        this.modification = modification;
        this.liste = liste;
    }

    @GetMapping
    public PageReponse<ValeurCatalogueReponse> lister(
            @PathVariable UUID id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate enVigueurLe,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "" + Pagination.TAILLE_PAR_DEFAUT) int taille) {
        return CatalogueMappeur.valeurs(liste.traiter(new ListerValeursCatalogueRequete(contexte.locataireId(),
                new CatalogueId(id), Optional.ofNullable(enVigueurLe), new Pagination(page, taille))));
    }

    @PostMapping
    public ResponseEntity<IdentifiantCreeReponse> creer(@PathVariable UUID id,
                                                        @RequestBody NouvelleValeurCatalogueDemande demande) {
        ValeurCatalogueId valeur = creation.traiter(new CreerValeurCatalogueCommande(contexte.locataireId(),
                new CatalogueId(id), demande.code(), demande.libelles(), Objects.requireNonNullElse(demande.ordre(), 0),
                Optional.ofNullable(demande.effetDu())));
        return ResponseEntity.created(URI.create(CatalogueController.CHEMIN + "/" + id + "/valeurs/" + valeur.valeur()))
                .body(new IdentifiantCreeReponse(valeur.valeur()));
    }

    @PutMapping("/{valeurId}")
    public ResponseEntity<Void> modifier(@PathVariable UUID id, @PathVariable UUID valeurId,
                                         @RequestBody ModificationValeurCatalogueDemande demande) {
        modification.traiter(new ModifierValeurCatalogueCommande(contexte.locataireId(), new CatalogueId(id),
                new ValeurCatalogueId(valeurId), demande.libelles(), Objects.requireNonNullElse(demande.ordre(), 0)));
        return ResponseEntity.noContent().build();
    }
}
