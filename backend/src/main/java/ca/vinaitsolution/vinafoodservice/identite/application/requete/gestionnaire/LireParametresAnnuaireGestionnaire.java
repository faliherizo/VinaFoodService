package ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.identite.application.port.SecretsAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.LireParametresAnnuaireRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.ParametresAnnuaireVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ParametresAnnuaireRepository;

import java.util.Optional;

/** Annuaire du tenant pour l'administration : jamais le secret du compte de service, seulement s'il est fourni au coffre. */
public class LireParametresAnnuaireGestionnaire {

    private final ParametresAnnuaireRepository parametres;
    private final SecretsAnnuaire secrets;

    public LireParametresAnnuaireGestionnaire(ParametresAnnuaireRepository parametres, SecretsAnnuaire secrets) {
        this.parametres = parametres;
        this.secrets = secrets;
    }

    public Optional<ParametresAnnuaireVue> traiter(LireParametresAnnuaireRequete requete) {
        ParametresAnnuaire lus = parametres.charger(requete.locataire());
        return Optional.of(new ParametresAnnuaireVue(lus.estActif(), lus.configuration().map(LireParametresAnnuaireGestionnaire::champs),
                secrets.estConfigure(requete.locataire()), lus.revision().version().numero()));
    }

    private static ParametresAnnuaireVue.Champs champs(ParametresAnnuaire.Configuration configuration) {
        ParametresAnnuaire.Recherche recherche = configuration.recherche();
        return new ParametresAnnuaireVue.Champs(configuration.url().texte(), recherche.basePersonnes().valeur(),
                recherche.attributIdentifiant().valeur(), recherche.baseGroupes().valeur(), configuration.compteService().valeur(),
                configuration.autorite().pem());
    }
}
