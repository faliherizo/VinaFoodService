package ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.CreerCatalogueCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.Catalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.CatalogueRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CatalogueId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CodeCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.Libelles;

import java.util.Optional;

/** Crée un catalogue (MT-04, CA-1) en version initiale, signée de son auteur ; l'unicité du code est garantie par la base. */
public class CreerCatalogueGestionnaire {

    private final CatalogueRepository catalogues;
    private final GenerateurIdentifiant generateur;
    private final Horloge horloge;

    public CreerCatalogueGestionnaire(CatalogueRepository catalogues, GenerateurIdentifiant generateur, Horloge horloge) {
        this.catalogues = catalogues;
        this.generateur = generateur;
        this.horloge = horloge;
    }

    @ModificationConfiguration(domaine = "referentiel.catalogue.creer")
    public CatalogueId traiter(CreerCatalogueCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<CodeCatalogue> code = erreurs.champ(() -> new CodeCatalogue(commande.code()));
        Optional<Libelles> libelles = erreurs.champ(() -> new Libelles(commande.libelles()));
        erreurs.verifier();
        Catalogue catalogue = new Catalogue(new CatalogueId(generateur.nouveau()), commande.locataire(),
                code.orElseThrow(), libelles.orElseThrow(), Revision.initiale(commande.auteur(), horloge.maintenant()));
        catalogues.ajouter(catalogue);
        return catalogue.id();
    }
}
