package ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.integration.application.commande.TesterConnecteurComptableCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PasserellesComptables;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeEchanges;
import ca.vinaitsolution.vinafoodservice.integration.application.service.SuiviComptable;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ResultatEchangeVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ConnecteurComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CollectionsAbsentes;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.ConnecteurComptableIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangeEchoue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ConnecteurComptableRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ResultatEchange;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeEchange;

import java.util.List;
import java.util.Optional;

/**
 * Essaie le connecteur financier (« Tester ») : connexion et authentification, sans effet dans le système comptable ; actif ou non. Les
 * collections du profil OData absentes des métadonnées sont nommées (VF-47).
 * Fonction administrative sur tout le tenant ; l'issue est rendue et tient la santé du connecteur.
 */
public class TesterConnecteurComptableGestionnaire {

    private final ConnecteurComptableRepository connecteurs;
    private final PasserellesComptables passerelles;
    private final SuiviComptable suivi;
    private final PorteeEchanges portee;

    public TesterConnecteurComptableGestionnaire(ConnecteurComptableRepository connecteurs, PasserellesComptables passerelles,
                                                 SuiviComptable suivi, PorteeEchanges portee) {
        this.connecteurs = connecteurs;
        this.passerelles = passerelles;
        this.suivi = suivi;
        this.portee = portee;
    }

    public ResultatEchangeVue traiter(TesterConnecteurComptableCommande commande) {
        portee.exigerToutLeTenant(PermissionIntegration.CONNECTER);
        ConnecteurComptable connecteur = connecteurs.charger(commande.locataire()).orElseThrow(ConnecteurComptableIntrouvable::new);
        try {
            suivi.executer(connecteur, () -> {
                passerelles.exiger(connecteur.parametres().protocole()).tester(connecteur);
                return connecteur;
            });
            return new ResultatEchangeVue(TypeEchange.TEST.name(), ResultatEchange.SUCCES.name(), Optional.empty(), Optional.empty());
        } catch (EchangeEchoue echec) {
            return new ResultatEchangeVue(TypeEchange.TEST.name(), ResultatEchange.ECHEC.name(), Optional.of(echec.code()), Optional.empty(),
                    echec instanceof CollectionsAbsentes absentes ? absentes.absentes() : List.of());
        }
    }
}
