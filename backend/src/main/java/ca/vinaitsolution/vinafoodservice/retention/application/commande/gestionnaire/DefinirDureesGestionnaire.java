package ca.vinaitsolution.vinafoodservice.retention.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.retention.application.commande.DefinirDureesCommande;
import ca.vinaitsolution.vinafoodservice.retention.domaine.entite.DureesRetention;
import ca.vinaitsolution.vinafoodservice.retention.domaine.port.DureesRetentionRepository;
import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.CategorieRetention;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Fixe les durées actives et d'archivage du tenant (MT-08 b, règles 1 et 4 ; MT-08 c, règle 2) : catégorie du code, durée dans ses bornes. */
public class DefinirDureesGestionnaire {

    static final String CATEGORIE_INCONNUE = "retention.categorie-inconnue";
    static final String DUREE_HORS_BORNES = "retention.duree-hors-bornes";

    private final DureesRetentionRepository politiques;

    public DefinirDureesGestionnaire(DureesRetentionRepository politiques) {
        this.politiques = politiques;
    }

    @ModificationConfiguration(domaine = "retention.politique.definir")
    public void traiter(DefinirDureesCommande commande) {
        List<ErreurChamp> erreurs = Stream.concat(
                commande.durees().entrySet().stream().flatMap(entree -> erreur(entree.getKey(), entree.getValue()).stream()),
                commande.archivages().entrySet().stream().flatMap(entree -> erreurArchivage(entree.getKey(), entree.getValue()).stream()))
                .sorted(Comparator.comparing(ErreurChamp::champ)).toList();
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
        politiques.enregistrer(new DureesRetention(commande.locataire(), parCategorie(commande.durees()), parCategorie(commande.archivages())));
    }

    private static Map<CategorieRetention, Integer> parCategorie(Map<String, Integer> jours) {
        return jours.entrySet().stream().collect(Collectors.toMap(entree -> CategorieRetention.valueOf(entree.getKey()), Map.Entry::getValue));
    }

    private static Optional<ErreurChamp> erreurArchivage(String nom, Integer jours) {
        String champ = "archivages." + nom;
        if (CategorieRetention.parNom(nom).isEmpty()) {
            return Optional.of(new ErreurChamp(champ, CATEGORIE_INCONNUE));
        }
        return jours != null && CategorieRetention.admetArchivage(jours) ? Optional.empty() : Optional.of(new ErreurChamp(champ, DUREE_HORS_BORNES));
    }

    private static Optional<ErreurChamp> erreur(String nom, Integer jours) {
        String champ = "durees." + nom;
        Optional<CategorieRetention> categorie = CategorieRetention.parNom(nom);
        if (categorie.isEmpty()) {
            return Optional.of(new ErreurChamp(champ, CATEGORIE_INCONNUE));
        }
        return jours != null && categorie.get().admet(jours) ? Optional.empty() : Optional.of(new ErreurChamp(champ, DUREE_HORS_BORNES));
    }
}
