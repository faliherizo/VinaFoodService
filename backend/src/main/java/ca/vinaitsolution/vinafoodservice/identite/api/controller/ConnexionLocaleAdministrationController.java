package ca.vinaitsolution.vinafoodservice.identite.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.CompteLocalDemande;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.ParametresConnexionLocaleDemande;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.ParametresConnexionLocaleReponse;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.DefinirParametresConnexionLocaleCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.OuvrirCompteLocalCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.DefinirParametresConnexionLocaleGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.OuvrirCompteLocalGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.LireParametresConnexionLocaleRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.LireParametresConnexionLocaleGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.ParametresConnexionLocaleVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CourrielCompte;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Objects;
import java.util.UUID;

/**
 * Administration de la connexion locale (EF-30, VM-02 CA-8) : réglage par tenant, ouverture du compte local d'un utilisateur par
 * l'administrateur des accès (un lien de définition du mot de passe part à l'adresse saisie).
 */
@RestController
public class ConnexionLocaleAdministrationController {

    static final String PARAMETRES = "/api/v1/acces/connexion-locale";
    static final String COMPTE = UtilisateurController.CHEMIN + "/{id}/compte-local";

    private final ContexteLocataire contexte;
    private final LireParametresConnexionLocaleGestionnaire lecture;
    private final DefinirParametresConnexionLocaleGestionnaire definition;
    private final OuvrirCompteLocalGestionnaire ouverture;

    public ConnexionLocaleAdministrationController(ContexteLocataire contexte, LireParametresConnexionLocaleGestionnaire lecture,
                                                   DefinirParametresConnexionLocaleGestionnaire definition,
                                                   OuvrirCompteLocalGestionnaire ouverture) {
        this.contexte = contexte;
        this.lecture = lecture;
        this.definition = definition;
        this.ouverture = ouverture;
    }

    @GetMapping(PARAMETRES)
    public ParametresConnexionLocaleReponse lire() {
        ParametresConnexionLocaleVue vue = lecture.traiter(new LireParametresConnexionLocaleRequete(contexte.locataireId())).orElseThrow();
        return new ParametresConnexionLocaleReponse(vue.estActive(), vue.essaisMaximum(), vue.verrouillageMinutes(),
                vue.validiteLienMinutes(), vue.longueurMinimale());
    }

    @PostMapping(PARAMETRES)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void definir(@RequestBody ParametresConnexionLocaleDemande demande) {
        definition.traiter(new DefinirParametresConnexionLocaleCommande(contexte.locataireId(), Boolean.TRUE.equals(demande.estActive()),
                entier(demande.essaisMaximum()), entier(demande.verrouillageMinutes()), entier(demande.validiteLienMinutes()),
                entier(demande.longueurMinimale())));
    }

    @PostMapping(COMPTE)
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void ouvrirCompte(@PathVariable UUID id, @RequestBody CompteLocalDemande demande) {
        ouverture.traiter(new OuvrirCompteLocalCommande(contexte.locataireId(), new UtilisateurId(id), new CourrielCompte(demande.courriel())));
    }

    /** Valeur absente : zéro, hors de toute borne, donc refusée sur son champ par le domaine. */
    private static int entier(Integer valeur) {
        return Objects.requireNonNullElse(valeur, 0);
    }
}
