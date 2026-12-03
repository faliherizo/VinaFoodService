package ca.vinaitsolution.vinafoodservice.referentiel.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.Catalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.Correspondance;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.ValeurCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.CatalogueIntrouvable;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.CodeCatalogueDejaUtilise;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.CollisionCorrespondance;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.CorrespondanceRemplacee;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.CatalogueRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.CorrespondanceRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.ValeurCatalogueRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CatalogueId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CorrespondanceId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.ValeurCatalogueId;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Doublure des trois ports d'écriture des catalogues ; mêmes garanties que les adaptateurs JDBC (suite de contrat). */
public final class CataloguesMemoire implements CatalogueRepository, ValeurCatalogueRepository, CorrespondanceRepository {

    private final Map<List<Object>, Catalogue> catalogues = new HashMap<>();
    private final Map<List<Object>, ValeurCatalogue> valeurs = new HashMap<>();
    private final Map<List<Object>, Correspondance> correspondances = new HashMap<>();

    @Override
    public void ajouter(Catalogue catalogue) {
        if (catalogues.values().stream().anyMatch(existant -> existant.locataire().equals(catalogue.locataire())
                && existant.code().equals(catalogue.code()))) {
            throw new CodeCatalogueDejaUtilise(CodeCatalogueDejaUtilise.CATALOGUE);
        }
        catalogues.put(List.of(catalogue.locataire(), catalogue.id()), catalogue);
    }

    @Override
    public void mettreAJour(Catalogue catalogue, VersionAgregat versionLue) {
        List<Object> cle = List.of(catalogue.locataire(), catalogue.id());
        Catalogue enregistre = catalogues.get(cle);
        if (enregistre == null) {
            throw new CatalogueIntrouvable();
        }
        if (!enregistre.revision().version().equals(versionLue)) {
            throw enregistre.revision().concurrente();
        }
        catalogues.put(cle, catalogue);
    }

    @Override
    public Optional<Catalogue> charger(LocataireId locataire, CatalogueId id) {
        return Optional.ofNullable(catalogues.get(List.of(locataire, id)));
    }

    /** Catalogues d'un tenant, par code : pour vérifier ce qu'un traitement a créé. */
    public List<Catalogue> catalogues(LocataireId locataire) {
        return catalogues.values().stream().filter(catalogue -> catalogue.locataire().equals(locataire))
                .sorted(Comparator.comparing(catalogue -> catalogue.code().valeur())).toList();
    }

    /** Valeurs d'un catalogue, dans leur ordre d'affichage. */
    public List<ValeurCatalogue> valeurs(Catalogue catalogue) {
        return valeurs.values().stream().filter(valeur -> valeur.identite().catalogue().equals(catalogue.id()))
                .sorted(Comparator.comparingInt(valeur -> valeur.presentation().ordre().valeur())).toList();
    }

    @Override
    public void ajouter(ValeurCatalogue valeur) {
        if (valeurs.values().stream().anyMatch(existante -> existante.locataire().equals(valeur.locataire())
                && existante.identite().catalogue().equals(valeur.identite().catalogue())
                && existante.identite().code().equals(valeur.identite().code()))) {
            throw new CodeCatalogueDejaUtilise(CodeCatalogueDejaUtilise.VALEUR);
        }
        valeurs.put(List.of(valeur.locataire(), valeur.id()), copie(valeur));
    }

    @Override
    public void mettreAJour(ValeurCatalogue valeur) {
        valeurs.replace(List.of(valeur.locataire(), valeur.id()), copie(valeur));
    }

    @Override
    public Optional<ValeurCatalogue> charger(LocataireId locataire, ValeurCatalogueId id) {
        return Optional.ofNullable(valeurs.get(List.of(locataire, id))).map(CataloguesMemoire::copie);
    }

    @Override
    public void ajouter(Correspondance correspondance) {
        if (correspondances.values().stream().anyMatch(existante -> existante.locataire().equals(correspondance.locataire())
                && existante.identite().catalogue().equals(correspondance.identite().catalogue())
                && existante.origine().equals(correspondance.origine()) && !existante.periode().estClose())) {
            throw new CollisionCorrespondance();
        }
        correspondances.put(List.of(correspondance.locataire(), correspondance.id()), copie(correspondance));
    }

    @Override
    public void remplacer(Correspondance fermee, Correspondance remplacante) {
        List<Object> cle = List.of(fermee.locataire(), fermee.id());
        if (correspondances.get(cle).periode().estClose()) {
            throw new CorrespondanceRemplacee();
        }
        correspondances.put(cle, copie(fermee));
        ajouter(remplacante);
    }

    @Override
    public Optional<Correspondance> charger(LocataireId locataire, CorrespondanceId id) {
        return Optional.ofNullable(correspondances.get(List.of(locataire, id))).map(CataloguesMemoire::copie);
    }

    private static ValeurCatalogue copie(ValeurCatalogue valeur) {
        return new ValeurCatalogue(valeur.identite(), valeur.presentation(), valeur.periode(), valeur.disponibilite());
    }

    private static Correspondance copie(Correspondance correspondance) {
        return new Correspondance(correspondance.identite(), correspondance.origine(), correspondance.cible(),
                correspondance.periode());
    }
}
