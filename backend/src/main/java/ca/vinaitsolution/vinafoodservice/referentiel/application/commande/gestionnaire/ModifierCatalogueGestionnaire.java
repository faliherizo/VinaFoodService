package ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.ModifierCatalogueCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.Catalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.CatalogueIntrouvable;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.CatalogueRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.Libelles;

/**
 * Modifie les libellés d'un catalogue sans toucher à son code (MT-04 bis, règle 1), sur la version lue seulement (EF-03,
 * ADR 0040) ; rend la nouvelle version.
 */
public class ModifierCatalogueGestionnaire {

    private final CatalogueRepository catalogues;
    private final Horloge horloge;

    public ModifierCatalogueGestionnaire(CatalogueRepository catalogues, Horloge horloge) {
        this.catalogues = catalogues;
        this.horloge = horloge;
    }

    @ModificationConfiguration(domaine = "referentiel.catalogue.modifier", objet = "catalogue")
    public VersionAgregat traiter(ModifierCatalogueCommande commande) {
        Libelles libelles = new Libelles(commande.libelles());
        Catalogue catalogue = catalogues.charger(commande.locataire(), commande.catalogue())
                .orElseThrow(CatalogueIntrouvable::new);
        Catalogue renomme = catalogue.renommer(libelles,
                new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        catalogues.mettreAJour(renomme, commande.versionLue());
        return renomme.revision().version();
    }
}
