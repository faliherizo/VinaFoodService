package ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.integration.application.commande.TesterConnecteurCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.service.ConnecteursDisponibles;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeEchanges;
import ca.vinaitsolution.vinafoodservice.integration.application.service.SuiviEchanges;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ResultatEchangeVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.ConnecteurIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangeEchoue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ConnecteurRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Echange;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ResultatEchange;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeEchange;

import java.util.Optional;

/**
 * Essaie le connecteur d'un fournisseur (« Tester ») : connexion et authentification, sans effet chez le fournisseur ; actif ou non.
 * Fonction administrative sur tout le tenant ; l'issue est rendue et consignée au journal.
 */
public class TesterConnecteurGestionnaire {

    private final ConnecteurRepository connecteurs;
    private final ConnecteursDisponibles disponibles;
    private final SuiviEchanges suivi;
    private final PorteeEchanges portee;

    public TesterConnecteurGestionnaire(ConnecteurRepository connecteurs, ConnecteursDisponibles disponibles, SuiviEchanges suivi,
                                        PorteeEchanges portee) {
        this.connecteurs = connecteurs;
        this.disponibles = disponibles;
        this.suivi = suivi;
        this.portee = portee;
    }

    public ResultatEchangeVue traiter(TesterConnecteurCommande commande) {
        portee.exigerToutLeTenant(PermissionIntegration.CONNECTER);
        Connecteur connecteur = connecteurs.charger(commande.locataire(), commande.fournisseur()).orElseThrow(ConnecteurIntrouvable::new);
        try {
            suivi.executer(connecteur, new SuiviEchanges.Appel<>(TypeEchange.TEST, () -> {
                disponibles.exiger(connecteur.parametres().protocole()).tester(connecteur);
                return connecteur;
            }, essaye -> new Echange.Resume(0, 0, Optional.empty(), Optional.empty())));
            return new ResultatEchangeVue(TypeEchange.TEST.name(), ResultatEchange.SUCCES.name(), Optional.empty(), Optional.empty());
        } catch (EchangeEchoue echec) {
            return new ResultatEchangeVue(TypeEchange.TEST.name(), ResultatEchange.ECHEC.name(), Optional.of(echec.code()), Optional.empty());
        }
    }
}
