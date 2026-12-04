package ca.vinaitsolution.vinafoodservice.catalogue.api.mappeur;

import ca.vinaitsolution.vinafoodservice.catalogue.api.dto.ConversionsDemande;
import ca.vinaitsolution.vinafoodservice.catalogue.api.dto.ModificationDenreeDemande;
import ca.vinaitsolution.vinafoodservice.catalogue.api.dto.NouvelArticleDemande;
import ca.vinaitsolution.vinafoodservice.catalogue.api.dto.PortionDemande;
import ca.vinaitsolution.vinafoodservice.catalogue.api.dto.ValeursNutritivesDemande;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.AjouterArticleCommande;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.DefinirConversionsCommande.ConversionSaisie;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.DefinirValeursNutritivesCommande;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.DefinirValeursNutritivesCommande.NutrimentSaisi;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.DefinirValeursNutritivesCommande.PortionSaisie;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.ModifierDenreeCommande;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.ModifierDenreeCommande.AllergeneSaisi;
import ca.vinaitsolution.vinafoodservice.catalogue.application.requete.ListerDenreesRequete;
import ca.vinaitsolution.vinafoodservice.catalogue.api.dto.DenreesDemande;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

/**
 * Demandes de l'API vers les requêtes et les saisies des commandes, sans validation : une liste absente est vide
 * (les éléments nuls des listes sont écartés par la configuration Jackson commune).
 */
public final class SaisieDenreeMappeur {

    private SaisieDenreeMappeur() {
    }

    public static ListerDenreesRequete requete(LocataireId locataire, DenreesDemande demande) {
        return new ListerDenreesRequete(locataire, Optional.ofNullable(demande.recherche()),
                new ListerDenreesRequete.Filtres(Optional.ofNullable(demande.categorieId()), Optional.ofNullable(demande.allergeneId()),
                        Boolean.TRUE.equals(demande.inclureRetirees())),
                new Pagination(Objects.requireNonNullElse(demande.page(), 1),
                        Objects.requireNonNullElse(demande.taille(), Pagination.TAILLE_PAR_DEFAUT)));
    }

    public static ModifierDenreeCommande.Saisie fiche(ModificationDenreeDemande demande) {
        return new ModifierDenreeCommande.Saisie(demande.code(), demande.nom(), Optional.ofNullable(demande.categorieId()),
                elements(demande.allergenes(), a -> new AllergeneSaisi(Optional.ofNullable(a.allergeneId()), a.presence())));
    }

    public static DefinirValeursNutritivesCommande.Saisie valeurs(ValeursNutritivesDemande demande) {
        return new DefinirValeursNutritivesCommande.Saisie(demande.base(), Optional.ofNullable(demande.portion()).map(SaisieDenreeMappeur::portion),
                Optional.ofNullable(demande.source()), elements(demande.nutriments(), n -> new NutrimentSaisi(n.nutriment(), n.quantite())));
    }

    public static List<ConversionSaisie> conversions(ConversionsDemande demande) {
        return elements(demande.conversions(), c -> new ConversionSaisie(Optional.ofNullable(c.uniteId()), c.facteur()));
    }

    public static AjouterArticleCommande.Saisie article(NouvelArticleDemande demande) {
        return new AjouterArticleCommande.Saisie(Optional.ofNullable(demande.fournisseurId()), demande.codeProduit(), demande.format(),
                Optional.ofNullable(demande.uniteCommandeId()), demande.facteur());
    }

    private static PortionSaisie portion(PortionDemande portion) {
        return new PortionSaisie(portion.valeur(), Optional.ofNullable(portion.uniteId()));
    }

    private static <D, S> List<S> elements(List<D> demandes, Function<D, S> saisie) {
        return Optional.ofNullable(demandes).orElse(List.of()).stream().map(saisie).toList();
    }
}
