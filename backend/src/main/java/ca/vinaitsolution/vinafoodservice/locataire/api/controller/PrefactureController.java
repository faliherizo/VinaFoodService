package ca.vinaitsolution.vinafoodservice.locataire.api.controller;

import ca.vinaitsolution.vinafoodservice.locataire.api.dto.CalculPrefacturesDemande;
import ca.vinaitsolution.vinafoodservice.locataire.api.dto.CalculPrefacturesReponse;
import ca.vinaitsolution.vinafoodservice.locataire.api.dto.PrefactureReponse;
import ca.vinaitsolution.vinafoodservice.locataire.api.mappeur.FacturationApiMappeur;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.CalculerPrefacturesCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.CalculerPrefacturesGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.ExporterPrefacturesRequete;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.ListerPrefacturesRequete;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.ExporterPrefacturesGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.ListerPrefacturesGestionnaire;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Préfactures des tenants (MT-10 c) : liste d'une période, calcul, export vers le logiciel comptable. */
@RestController
@RequestMapping(PrefactureController.CHEMIN)
public class PrefactureController {

    static final String CHEMIN = "/api/v1/plateforme/prefactures";

    private final ListerPrefacturesGestionnaire liste;
    private final ExporterPrefacturesGestionnaire export;
    private final CalculerPrefacturesGestionnaire calcul;

    public PrefactureController(ListerPrefacturesGestionnaire liste, ExporterPrefacturesGestionnaire export,
                                CalculerPrefacturesGestionnaire calcul) {
        this.liste = liste;
        this.export = export;
        this.calcul = calcul;
    }

    @GetMapping
    public List<PrefactureReponse> lister(@RequestParam(required = false) String periode) {
        return liste.traiter(new ListerPrefacturesRequete(periode)).stream().map(FacturationApiMappeur::reponse).toList();
    }

    @PostMapping("/calcul")
    public CalculPrefacturesReponse calculer(@RequestBody CalculPrefacturesDemande demande) {
        return new CalculPrefacturesReponse(calcul.traiter(new CalculerPrefacturesCommande(demande.periode())));
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> exporter(@RequestParam(required = false) String periode, @RequestParam(required = false) String format) {
        return FacturationApiMappeur.fichier(export.traiter(new ExporterPrefacturesRequete(periode, format)).orElseThrow());
    }
}
