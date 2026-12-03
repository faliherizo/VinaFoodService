package ca.vinaitsolution.vinafoodservice.configuration.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.configuration.api.dto.FormulaireDemande;
import ca.vinaitsolution.vinafoodservice.configuration.api.dto.FormulaireReponse;
import ca.vinaitsolution.vinafoodservice.configuration.api.dto.IdentifiantFormulaireReponse;
import ca.vinaitsolution.vinafoodservice.configuration.api.mappeur.FormulaireMappeur;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.CreerFormulaireCommande;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.gestionnaire.CreerFormulaireGestionnaire;
import ca.vinaitsolution.vinafoodservice.configuration.application.requete.ListerFormulairesRequete;
import ca.vinaitsolution.vinafoodservice.configuration.application.requete.gestionnaire.ListerFormulairesGestionnaire;
import ca.vinaitsolution.vinafoodservice.configuration.application.vue.SaisieFormulaireVue;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.FormulaireId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Formulaires d'événement du tenant (MT-06 b) : liste et création. */
@RestController
@RequestMapping(FormulaireController.CHEMIN)
public class FormulaireController {

    public static final String CHEMIN = "/api/v1/configuration/formulaires";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final ListerFormulairesGestionnaire liste;
    private final CreerFormulaireGestionnaire creation;

    public FormulaireController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, ListerFormulairesGestionnaire liste,
                                CreerFormulaireGestionnaire creation) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.liste = liste;
        this.creation = creation;
    }

    @GetMapping
    public List<FormulaireReponse> lister() {
        return liste.traiter(new ListerFormulairesRequete(contexte.locataireId())).stream().map(FormulaireMappeur::formulaire).toList();
    }

    @PostMapping
    public ResponseEntity<IdentifiantFormulaireReponse> creer(@RequestBody FormulaireDemande demande) {
        FormulaireId cree = creation.traiter(new CreerFormulaireCommande(contexte.locataireId(), new SaisieFormulaireVue(
                Optional.ofNullable(demande.code()), Objects.requireNonNullElse(demande.libelles(), Map.of()),
                FormulaireMappeur.champs(demande.champs())), utilisateur.acteur()));
        return ResponseEntity.created(URI.create(CHEMIN + "/" + cree.valeur())).body(new IdentifiantFormulaireReponse(cree.valeur()));
    }
}
