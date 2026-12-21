package ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.AppliquerLotCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CibleReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.port.UniteDeTravailReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.service.CiblesReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.service.LectureLot;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.OptionsRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.LotReprise;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.LotRepriseIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.LotRepriseRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LotRepriseId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Trace;

import java.util.List;
import java.util.Optional;

/**
 * Applique un lot de reprise, ou le rejoue (VF-29, EF-59) : en une seule transaction, le lot est relu verrouillé sur la version
 * lue, son fichier conservé est relu, le module cible revalide chaque ligne contre l'état du jour et écrit par ses commandes celles
 * dont la clé naturelle n'existe pas encore ; les verdicts remplacent le rapport. Rejouer n'écrit que ce qui manque : rien ne se
 * duplique. Une écriture refusée annule tout le lot.
 */
public class AppliquerLotGestionnaire {

    private final CiblesReprise cibles;
    private final PorteeReprise portee;
    private final Services services;

    /** Dépôt des lots, transaction du lot et horloge. */
    public record Services(LotRepriseRepository lots, UniteDeTravailReprise transaction, Horloge horloge) {
    }

    public AppliquerLotGestionnaire(CiblesReprise cibles, PorteeReprise portee, Services services) {
        this.cibles = cibles;
        this.portee = portee;
        this.services = services;
    }

    /**
     * @throws LotRepriseIntrouvable   si le lot est inconnu ou d'un autre tenant
     * @throws ModificationConcurrente si le lot a changé depuis la version lue
     */
    @ModificationConfiguration(domaine = "integration.reprise.appliquer", objet = "lot")
    public LotRepriseId traiter(AppliquerLotCommande commande) {
        portee.exigerToutLeTenant(PermissionIntegration.REPRENDRE);
        return services.transaction().executer(() -> appliquer(commande));
    }

    private LotRepriseId appliquer(AppliquerLotCommande commande) {
        LotReprise lot = services.lots().verrouiller(commande.locataire(), commande.lot()).orElseThrow(LotRepriseIntrouvable::new);
        if (!lot.suivi().version().equals(commande.versionLue())) {
            Trace derniere = lot.suivi().application().orElse(lot.depot());
            throw new ModificationConcurrente(Optional.of(derniere.par().sujet()), derniere.le());
        }
        CibleReprise cible = cibles.exiger(lot.contenu().type());
        List<LigneRepriseVue> lignes = LectureLot.lignes(lot.contenu().fichier(), cible.gabarit());
        LotReprise applique = lot.appliquer(LectureLot.verdicts(lignes, cible.appliquer(commande.locataire(), lignes,
                new OptionsRepriseVue(lot.contenu().activer(), lot.contenu().dateOuverture()), commande.auteur())),
                new Trace(commande.auteur(), services.horloge().maintenant()));
        services.lots().mettreAJour(applique, commande.versionLue());
        return applique.id();
    }
}
