package ca.vinaitsolution.vinafoodservice.integration.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ExceptionMetier;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CibleListesPrix;
import ca.vinaitsolution.vinafoodservice.integration.application.port.ConnecteurFournisseur;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ListePrixAppliqueeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ListePrixRecueVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ResultatEchangeVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangeEchoue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ConnecteurRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Echange;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ResultatEchange;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeEchange;

import java.util.Optional;

/**
 * Tirage d'une liste de prix par un connecteur (EF-09, ADR 0157), à la demande ou planifié : la liste tirée est remise à la tarification,
 * qui la contrôle et la met en quarantaine comme un fichier (VF-03). Un refus de la tarification compte comme un échec du connecteur.
 * Le prochain tirage planifié est reprogrammé après chaque essai, réussi ou non.
 */
public class TirageListesPrix {

    public static final String LISTE_REFUSEE = "integration.echanges.liste-refusee";
    public static final String QUARANTAINE = "integration.echanges.lignes-en-quarantaine";

    private final ConnecteursDisponibles disponibles;
    private final CibleListesPrix cible;
    private final SuiviEchanges suivi;
    private final Planning planning;

    /** Connecteurs (santé) et horloge, pour reprogrammer le tirage. */
    public record Planning(ConnecteurRepository connecteurs, Horloge horloge) {
    }

    public TirageListesPrix(ConnecteursDisponibles disponibles, CibleListesPrix cible, SuiviEchanges suivi, Planning planning) {
        this.disponibles = disponibles;
        this.cible = cible;
        this.suivi = suivi;
        this.planning = planning;
    }

    public ResultatEchangeVue tirer(Connecteur connecteur, Acteur auteur) {
        ConnecteurFournisseur strategie = disponibles.exiger(connecteur.parametres().protocole());
        try {
            ListePrixAppliqueeVue liste = suivi.executer(connecteur, new SuiviEchanges.Appel<>(TypeEchange.PRIX,
                    () -> charger(connecteur, strategie, auteur), TirageListesPrix::resumer));
            return new ResultatEchangeVue(TypeEchange.PRIX.name(), ResultatEchange.SUCCES.name(),
                    Optional.of(QUARANTAINE).filter(code -> liste.enQuarantaine() > 0), Optional.of(liste));
        } catch (EchangeEchoue echec) {
            return new ResultatEchangeVue(TypeEchange.PRIX.name(), ResultatEchange.ECHEC.name(), Optional.of(echec.code()),
                    Optional.empty());
        } finally {
            reprogrammer(connecteur);
        }
    }

    private ListePrixAppliqueeVue charger(Connecteur connecteur, ConnecteurFournisseur strategie, Acteur auteur) {
        ListePrixRecueVue recue = new ListePrixRecueVue(connecteur.fournisseur().valeur(), strategie.tirerPrix(connecteur), auteur);
        try {
            return cible.charger(connecteur.locataire(), recue);
        } catch (ValidationEchouee refus) {
            throw new EchangeEchoue(refus.erreurs().getFirst().code());
        } catch (EchangeEchoue echec) {
            throw echec;
        } catch (ExceptionMetier refus) {
            throw new EchangeEchoue(LISTE_REFUSEE);
        }
    }

    private static Echange.Resume resumer(ListePrixAppliqueeVue liste) {
        return new Echange.Resume(liste.lignes(), liste.enQuarantaine(), Optional.of(QUARANTAINE).filter(code -> liste.enQuarantaine() > 0),
                Optional.empty());
    }

    private void reprogrammer(Connecteur connecteur) {
        ConnecteurRepository connecteurs = planning.connecteurs();
        connecteurs.noterSante(connecteur.locataire(), connecteur.fournisseur(), connecteurs.sante(connecteur.locataire(),
                connecteur.fournisseur()).programmer(connecteur.parametres().frequence().intervalle()
                .map(planning.horloge().maintenant()::plus)));
    }
}
