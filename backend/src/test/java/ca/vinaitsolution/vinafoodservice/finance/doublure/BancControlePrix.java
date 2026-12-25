package ca.vinaitsolution.vinafoodservice.finance.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.FaireAvancerDemandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.PreparerDemandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.RemplacerParametresControleGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.SaisirFactureGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.port.UniteDeTravailFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ControlerSemaineGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.LireCommandeAFacturerGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.LireDemandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.LireParametresControleGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ListerDemandesGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ReferencesControleGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.service.ControleFactures;
import ca.vinaitsolution.vinafoodservice.finance.application.service.DeviseTenue;
import ca.vinaitsolution.vinafoodservice.finance.application.service.PorteeControle;
import ca.vinaitsolution.vinafoodservice.finance.application.service.ProjectionControle;
import ca.vinaitsolution.vinafoodservice.finance.application.service.TauxEnVigueur;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ParametresFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionControlePrix;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/** Banc d'essai du contrôle des prix facturés : gestionnaires réels sur la doublure, les sources fixes et une portée réglable. */
public final class BancControlePrix {

    public final LocataireId locataire = new LocataireId(UUID.randomUUID());
    public final ControlePrixMemoire registres = new ControlePrixMemoire();
    public final SourcesControlePrixFixes sources = new SourcesControlePrixFixes();
    public final HorlogeReglable horloge = new HorlogeReglable(ControlePrixFabrique.LE);
    public final List<EvenementDomaine> evenements = new ArrayList<>();
    public final TauxChangeMemoire taux = new TauxChangeMemoire();
    private String deviseTenue = "CAD";
    private final Map<String, Optional<Set<UUID>>> portees = new HashMap<>();
    private Optional<String> fournisseurRattache = Optional.empty();
    private final GenerateurIdentifiant identifiants = UUID::randomUUID;
    private final UniteDeTravailFinance unite = Supplier::get;
    private final PorteeControle portee = new PorteeControle(new PorteeUtilisateur() {
        @Override
        public Optional<Set<UUID>> installationsAutorisees(String permission) {
            return portees.getOrDefault(permission, Optional.empty());
        }

        @Override
        public Optional<String> fournisseurRattache() {
            return fournisseurRattache;
        }
    });
    private final ControleFactures controle = new ControleFactures(sources, sources);

    /** Restreint la permission aux seuls sites nommés (aucun : la permission n'est pas détenue). */
    public void restreindre(PermissionControlePrix permission, UUID... sites) {
        portees.put(permission.code(), Optional.of(Set.of(sites)));
    }

    /** L'utilisateur est le fournisseur rattaché donné : ses permissions valent sur ses seules factures. */
    public void rattacher(FournisseurId fournisseur) {
        fournisseurRattache = Optional.of(fournisseur.valeur().toString());
        for (PermissionControlePrix permission : PermissionControlePrix.values()) {
            portees.put(permission.code(), Optional.of(Set.of(UUID.randomUUID())));
        }
    }

    public SaisirFactureGestionnaire saisir() {
        return new SaisirFactureGestionnaire(registres, new SaisirFactureGestionnaire.Sources(sources, sources, tauxEnVigueur()),
                new SaisirFactureGestionnaire.Services(portee, horloge, identifiants, evenements::add));
    }

    /** Taux en vigueur du référentiel {@link #taux}, vers la devise de tenue réglée par {@link #tenirEn} (CAD par défaut). */
    public TauxEnVigueur tauxEnVigueur() {
        return new TauxEnVigueur(new DeviseTenue(tenant -> Optional.of(new ParametresFinanceVue(Optional.empty(), deviseTenue, 1))),
                taux);
    }

    /** Fixe la devise de tenue du tenant. */
    public void tenirEn(String devise) {
        deviseTenue = devise;
    }

    public PreparerDemandeGestionnaire preparer() {
        return new PreparerDemandeGestionnaire(new PreparerDemandeGestionnaire.Depots(registres, registres, registres, registres),
                new PreparerDemandeGestionnaire.Services(controle, portee, unite, horloge, identifiants));
    }

    public FaireAvancerDemandeGestionnaire avancer() {
        return new FaireAvancerDemandeGestionnaire(registres, registres, new FaireAvancerDemandeGestionnaire.Services(portee, horloge, unite,
                evenements::add));
    }

    public RemplacerParametresControleGestionnaire remplacerParametres() {
        return new RemplacerParametresControleGestionnaire(registres, horloge);
    }

    public ControlerSemaineGestionnaire controler() {
        return new ControlerSemaineGestionnaire(registres, controle, new ProjectionControle(registres, sources), portee);
    }

    public ReferencesControleGestionnaire references() {
        return new ReferencesControleGestionnaire(registres, sources, portee, new ReferencesControleGestionnaire.Contexte(horloge,
                new DeviseTenue(tenant -> Optional.of(new ParametresFinanceVue(Optional.empty(), deviseTenue, 1)))));
    }

    public LireCommandeAFacturerGestionnaire lireCommande() {
        return new LireCommandeAFacturerGestionnaire(sources, sources, sources, portee);
    }

    public ListerDemandesGestionnaire lister() {
        return new ListerDemandesGestionnaire(registres, portee);
    }

    public LireDemandeGestionnaire lire() {
        return new LireDemandeGestionnaire(registres, portee);
    }

    public LireParametresControleGestionnaire lireParametres() {
        return new LireParametresControleGestionnaire(registres);
    }
}
