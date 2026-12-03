package ca.vinaitsolution.vinafoodservice.referentiel.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.Catalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.Correspondance;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.ValeurCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CatalogueId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CodeCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CodeSource;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CodeValeur;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CorrespondanceId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.Libelles;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.OrdreAffichage;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.SystemeSource;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.ValeurCatalogueId;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

/** Données de test des catalogues (MT-04) : valeurs et correspondances en vigueur depuis {@link #DEBUT}. */
public final class CatalogueFabrique {

    public static final LocalDate DEBUT = LocalDate.parse("2020-01-01");
    public static final Acteur CREATRICE = new Acteur("creatrice-test");
    public static final Acteur MODIFICATEUR = new Acteur("modificateur-test");
    /** Instants tronqués à la microseconde : PostgreSQL ne conserve pas les nanosecondes. */
    public static final Instant CREE_LE = Instant.parse("2026-11-20T09:00:00Z");
    public static final Instant MODIFIE_LE = Instant.parse("2026-11-27T14:03:00Z");

    private CatalogueFabrique() {
    }

    public static Catalogue catalogue(LocataireId locataire, String code) {
        return new Catalogue(new CatalogueId(UUID.randomUUID()), locataire, new CodeCatalogue(code), libelles(code),
                Revision.initiale(CREATRICE, CREE_LE));
    }

    /** Modification du catalogue préparée sur sa version courante, par {@link #MODIFICATEUR}. */
    public static Modification modificationSur(Catalogue catalogue) {
        return new Modification(catalogue.revision().version(), MODIFICATEUR, MODIFIE_LE);
    }

    public static ValeurCatalogue valeur(Catalogue catalogue, String code) {
        return catalogue.ajouterValeur(new ValeurCatalogueId(UUID.randomUUID()), new CodeValeur(code),
                presentation(code, 0), DEBUT);
    }

    public static ValeurCatalogue.Presentation presentation(String libelle, int ordre) {
        return new ValeurCatalogue.Presentation(libelles(libelle), new OrdreAffichage(ordre));
    }

    public static Correspondance.Origine origine(String systeme, String code) {
        return new Correspondance.Origine(new SystemeSource(systeme), new CodeSource(code));
    }

    public static Correspondance correspondance(ValeurCatalogue cible, Correspondance.Origine origine) {
        return cible.correspondre(new CorrespondanceId(UUID.randomUUID()), cible.identite().catalogue(), origine, DEBUT);
    }

    public static Libelles libelles(String francais) {
        return new Libelles(Map.of("fr-CA", francais));
    }
}
