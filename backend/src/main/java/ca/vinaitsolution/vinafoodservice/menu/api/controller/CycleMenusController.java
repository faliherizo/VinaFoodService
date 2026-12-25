package ca.vinaitsolution.vinafoodservice.menu.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.CycleDetailReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.CycleReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.IdentifiantCreeReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.NouveauCycleDemande;
import ca.vinaitsolution.vinafoodservice.menu.api.mappeur.MenuMappeur;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.CreerCycleCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.CreerNouvelleVersionCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.CreerCycleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.CreerNouvelleVersionGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.LireCycleRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.ListerCyclesRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.LireCycleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ListerCyclesGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleIntrouvable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.Optional;
import java.util.UUID;

/**
 * Cycles de menus des sites : liste paginée, création calée sur les cédules, lecture (VF-07b) et nouvelle version d'un cycle approuvé
 * (VF-90, ADR 0205).
 */
@RestController
@RequestMapping(CycleMenusController.CHEMIN)
public class CycleMenusController {

    static final String CHEMIN = "/api/v1/menu/cycles";

    private final ContexteLocataire contexte;
    private final CreerCycleGestionnaire creation;
    private final ListerCyclesGestionnaire liste;
    private final LireCycleGestionnaire lecture;
    private final Versions versions;

    /** Contexte de l'utilisatrice et création d'une nouvelle version (VF-90). */
    @Component
    public record Versions(ContexteUtilisateur utilisateur, CreerNouvelleVersionGestionnaire creation) {
    }

    public CycleMenusController(ContexteLocataire contexte, CreerCycleGestionnaire creation, Lectures lectures, Versions versions) {
        this.contexte = contexte;
        this.creation = creation;
        this.liste = lectures.liste();
        this.lecture = lectures.lecture();
        this.versions = versions;
    }

    /** Liste paginée et lecture d'un cycle. */
    @Component
    public record Lectures(ListerCyclesGestionnaire liste, LireCycleGestionnaire lecture) {
    }

    @GetMapping
    public PageReponse<CycleReponse> listerCycles(@RequestParam(required = false) UUID siteId, @RequestParam(defaultValue = "1") int page,
                                            @RequestParam(defaultValue = "" + Pagination.TAILLE_PAR_DEFAUT) int taille) {
        return MenuMappeur.cycles(liste.traiter(new ListerCyclesRequete(contexte.locataireId(), Optional.ofNullable(siteId),
                new Pagination(page, taille))));
    }

    @PostMapping
    public ResponseEntity<IdentifiantCreeReponse> creerCycle(@RequestBody NouveauCycleDemande demande) {
        CycleId id = creation.traiter(new CreerCycleCommande(contexte.locataireId(), Optional.ofNullable(demande.siteId()),
                demande.nom(), new CreerCycleCommande.Periode(demande.dureeJours(), Optional.ofNullable(demande.debut()))));
        return ResponseEntity.created(URI.create(CHEMIN + "/" + id.valeur())).body(new IdentifiantCreeReponse(id.valeur()));
    }

    @PostMapping("/{id}/nouvelle-version")
    @Operation(operationId = "creerNouvelleVersionCycle",
            summary = "Nouvelle version d'un cycle approuvé : un brouillon qui reprend sa composition et garde le lien vers lui")
    public ResponseEntity<IdentifiantCreeReponse> creerNouvelleVersion(@PathVariable UUID id) {
        CycleId nouvelle = versions.creation().traiter(new CreerNouvelleVersionCommande(contexte.locataireId(), new CycleId(id),
                versions.utilisateur().acteur()));
        return ResponseEntity.created(URI.create(CHEMIN + "/" + nouvelle.valeur())).body(new IdentifiantCreeReponse(nouvelle.valeur()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CycleDetailReponse> lireCycle(@PathVariable UUID id) {
        CycleDetailReponse cycle = lecture.traiter(new LireCycleRequete(contexte.locataireId(), new CycleId(id))).map(MenuMappeur::detail)
                .orElseThrow(CycleIntrouvable::new);
        return ResponseEntity.ok().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(cycle.version())))
                .body(cycle);
    }
}
