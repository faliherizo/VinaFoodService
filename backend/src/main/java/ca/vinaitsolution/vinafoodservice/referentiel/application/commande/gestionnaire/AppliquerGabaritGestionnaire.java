package ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.AppliquerGabaritCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.GabaritsReferentiels;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.GabaritsReferentiels.CatalogueGabarit;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.GabaritsReferentiels.Gabarit;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.Catalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.ValeurCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.GabaritIntrouvable;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.CatalogueRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.ValeurCatalogueRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CatalogueId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CodeCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CodeValeur;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.Libelles;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.OrdreAffichage;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.ValeurCatalogueId;

import java.time.LocalDate;

/**
 * Donne à un tenant neuf les catalogues d'un gabarit et leurs valeurs initiales (VF-00b, CA-1), en vigueur dès aujourd'hui. L'ordre
 * d'une valeur est son rang multiplié par {@value #PAS_ORDRE}, ce qui laisse le tenant en intercaler. Une seule entrée de journal
 * nomme le gabarit (CA-4).
 */
public class AppliquerGabaritGestionnaire {

    static final int PAS_ORDRE = 10;

    private final GabaritsReferentiels gabarits;
    private final Depots depots;
    private final GenerateurIdentifiant generateur;
    private final Horloge horloge;

    /** Où vont les catalogues et leurs valeurs. */
    public record Depots(CatalogueRepository catalogues, ValeurCatalogueRepository valeurs) {
    }

    public AppliquerGabaritGestionnaire(GabaritsReferentiels gabarits, Depots depots, GenerateurIdentifiant generateur, Horloge horloge) {
        this.gabarits = gabarits;
        this.depots = depots;
        this.generateur = generateur;
        this.horloge = horloge;
    }

    /** @return le nombre de catalogues créés */
    @ModificationConfiguration(domaine = "referentiel.gabarit.appliquer")
    public int traiter(AppliquerGabaritCommande commande) {
        Gabarit gabarit = gabarits.charger(commande.gabarit()).orElseThrow(() -> new GabaritIntrouvable(commande.gabarit()));
        Revision revision = Revision.initiale(commande.auteur(), horloge.maintenant());
        LocalDate effet = horloge.aujourdhui();
        gabarit.catalogues().forEach(type -> creer(commande, type, revision, effet));
        return gabarit.catalogues().size();
    }

    private void creer(AppliquerGabaritCommande commande, CatalogueGabarit type, Revision revision, LocalDate effet) {
        Catalogue catalogue = new Catalogue(new CatalogueId(generateur.nouveau()), commande.locataire(), new CodeCatalogue(type.code()),
                new Libelles(type.libelles()), revision);
        depots.catalogues().ajouter(catalogue);
        for (int rang = 0; rang < type.valeurs().size(); rang++) {
            GabaritsReferentiels.ValeurGabarit valeur = type.valeurs().get(rang);
            ValeurCatalogue ajoutee = catalogue.ajouterValeur(new ValeurCatalogueId(generateur.nouveau()), new CodeValeur(valeur.code()),
                    new ValeurCatalogue.Presentation(new Libelles(valeur.libelles()), new OrdreAffichage((rang + 1) * PAS_ORDRE)), effet);
            depots.valeurs().ajouter(ajoutee);
        }
    }
}
