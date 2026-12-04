package ca.vinaitsolution.vinafoodservice.catalogue.doublure;

import ca.vinaitsolution.vinafoodservice.catalogue.domaine.entite.ArticleFournisseur;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.entite.Denree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.ArticleDejaReference;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.CodeDenreeDejaUtilise;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.DenreeIntrouvable;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.port.DenreeRepository;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Doublure du port d'écriture des denrées ; mêmes garanties que l'adaptateur JPA (suite de contrat) : code unique dans le tenant,
 * produit actif d'un fournisseur référencé une seule fois dans le tenant, mise à jour conditionnée à la version lue. La denrée est
 * immuable : la doublure la conserve telle quelle.
 */
public final class DenreeRepositoryMemoire implements DenreeRepository {

    private final Map<List<Object>, Denree> denrees = new LinkedHashMap<>();

    @Override
    public void ajouter(Denree denree) {
        verifierUnicite(denree);
        denrees.put(cle(denree.locataire(), denree.id()), denree);
    }

    @Override
    public Optional<Denree> charger(LocataireId locataire, DenreeId denree) {
        return Optional.ofNullable(denrees.get(cle(locataire, denree)));
    }

    @Override
    public void mettreAJour(Denree denree, VersionAgregat versionLue) {
        Denree courante = charger(denree.locataire(), denree.id()).orElseThrow(DenreeIntrouvable::new);
        if (!courante.revision().version().equals(versionLue)) {
            throw courante.revision().concurrente();
        }
        verifierUnicite(denree);
        denrees.put(cle(denree.locataire(), denree.id()), denree);
    }

    /** Toutes les denrées, pour la doublure de lecture. */
    List<Denree> toutes() {
        return List.copyOf(denrees.values());
    }

    private void verifierUnicite(Denree denree) {
        List<Denree> autres = denrees.values().stream().filter(autre -> autre.locataire().equals(denree.locataire()))
                .filter(autre -> !autre.id().equals(denree.id())).toList();
        if (autres.stream().anyMatch(autre -> autre.contenu().fiche().code().equals(denree.contenu().fiche().code()))) {
            throw new CodeDenreeDejaUtilise();
        }
        List<ArticleFournisseur> articles = autres.stream().flatMap(autre -> autre.contenu().articles().stream()).toList();
        if (denree.contenu().articles().stream().anyMatch(article -> articles.stream().anyMatch(article::designeLeMemeProduitQue))) {
            throw new ArticleDejaReference();
        }
    }

    private static List<Object> cle(LocataireId locataire, DenreeId denree) {
        return List.of(locataire, denree);
    }
}
