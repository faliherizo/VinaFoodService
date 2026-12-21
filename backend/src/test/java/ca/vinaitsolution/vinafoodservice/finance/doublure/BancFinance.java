package ca.vinaitsolution.vinafoodservice.finance.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.AnnulerTransfertGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.DeciderTransfertGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.EnvoyerTransfertGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.RecevoirTransfertGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.RemplacerParametresFinanceGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.port.UniteDeTravailFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.LireParametresFinanceGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.LireTransfertGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ListerLotsTransferablesGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ListerMetsFinanceGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ListerTransfertsGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.RechercherDenreesFinanceGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ReferencesFinanceGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.service.AccesTransferts;
import ca.vinaitsolution.vinafoodservice.finance.application.service.PiecesComptables;
import ca.vinaitsolution.vinafoodservice.finance.application.service.ValorisationTransferts;
import ca.vinaitsolution.vinafoodservice.finance.application.service.VerificationEnvoi;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;

import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/** Banc d'essai de l'application finance : gestionnaires réels sur la doublure, les sources fixes et une portée réglable. */
public final class BancFinance {

    public final LocataireId locataire = FinanceFabrique.locataire();
    public final FinanceMemoire registres = new FinanceMemoire();
    public final BudgetsMemoire budgets = new BudgetsMemoire(new ControlePrixMemoire());
    public final SourcesFinanceFixes sources = new SourcesFinanceFixes();
    public final HorlogeReglable horloge = new HorlogeReglable(FinanceFabrique.LE);
    public final List<EvenementDomaine> evenements = new ArrayList<>();
    private final Map<String, Set<UUID>> portees = new HashMap<>();
    private final PorteeUtilisateur portee = permission -> Optional.ofNullable(portees.get(permission));
    private final GenerateurIdentifiant identifiants = UUID::randomUUID;
    private final UniteDeTravailFinance unite = Supplier::get;
    private final ValorisationTransferts valorisation = new ValorisationTransferts(sources, sources, horloge);
    private final AccesTransferts acces = new AccesTransferts(registres, portee);

    /** Restreint la permission aux seuls sites nommés (sans appel, toute permission vaut pour tous les sites). */
    public void restreindre(String permission, UUID... sites) {
        portees.put(permission, Set.of(sites));
    }

    public EnvoyerTransfertGestionnaire envoyer() {
        return new EnvoyerTransfertGestionnaire(new EnvoyerTransfertGestionnaire.Depots(registres, registres, registres),
                new EnvoyerTransfertGestionnaire.Services(new VerificationEnvoi(new VerificationEnvoi.Sources(sources, sources, sources), portee),
                        valorisation, unite, horloge, identifiants));
    }

    public DeciderTransfertGestionnaire decider() {
        return new DeciderTransfertGestionnaire(acces, valorisation, new DeciderTransfertGestionnaire.Services(horloge, unite));
    }

    public RecevoirTransfertGestionnaire recevoir() {
        return new RecevoirTransfertGestionnaire(acces, valorisation, new RecevoirTransfertGestionnaire.Services(horloge, unite, identifiants,
                evenements::add));
    }

    public AnnulerTransfertGestionnaire annuler() {
        return new AnnulerTransfertGestionnaire(acces, valorisation, new AnnulerTransfertGestionnaire.Services(horloge, unite,
                evenements::add));
    }

    public ListerLotsTransferablesGestionnaire listerLots() {
        return new ListerLotsTransferablesGestionnaire(sources, sources, portee);
    }

    public RemplacerParametresFinanceGestionnaire remplacerParametres() {
        return new RemplacerParametresFinanceGestionnaire(registres, new PiecesComptables(budgets, budgets), horloge);
    }

    public ListerTransfertsGestionnaire lister() {
        return new ListerTransfertsGestionnaire(registres, sources, portee);
    }

    public LireTransfertGestionnaire lire() {
        return new LireTransfertGestionnaire(registres, portee);
    }

    public ReferencesFinanceGestionnaire references() {
        return new ReferencesFinanceGestionnaire(sources, sources, registres, portee);
    }

    public RechercherDenreesFinanceGestionnaire rechercher() {
        return new RechercherDenreesFinanceGestionnaire(sources);
    }

    public ListerMetsFinanceGestionnaire listerMets() {
        return new ListerMetsFinanceGestionnaire(sources);
    }

    public LireParametresFinanceGestionnaire lireParametres() {
        return new LireParametresFinanceGestionnaire(registres);
    }
}
