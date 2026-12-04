package ca.vinaitsolution.vinafoodservice.catalogue.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.DefinirValeursNutritivesCommande;
import ca.vinaitsolution.vinafoodservice.catalogue.application.port.ReferencesCatalogue;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.entite.Denree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.BaseNutritive;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.Nutriment;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.SourceValeurs;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.ValeursNutritives;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/**
 * Définit les valeurs nutritives d'une denrée (EF-30) sur la version lue (ADR 0040) : base (100 g ou portion), portion dans une
 * unité en vigueur du tenant (ou l'unité déjà déclarée), source, et une quantité par nutriment déclaré, sans doublon.
 */
public class DefinirValeursNutritivesGestionnaire extends EditionDenreeGestionnaire {

    static final String UNITE_INCONNUE = "catalogue.nutrition.unite-inconnue";
    static final String NUTRIMENT_EN_DOUBLE = "catalogue.nutrition.nutriment-en-double";

    public DefinirValeursNutritivesGestionnaire(Services services) {
        super(services);
    }

    @ModificationConfiguration(domaine = "catalogue.nutrition.definir", objet = "denree")
    public VersionAgregat traiter(DefinirValeursNutritivesCommande commande) {
        Denree courante = charger(commande.locataire(), commande.denree());
        DefinirValeursNutritivesCommande.Saisie saisie = commande.saisie();
        ErreursValidation erreurs = new ErreursValidation();
        Optional<BaseNutritive> base = erreurs.champ(() -> BaseNutritive.lire(saisie.base()));
        Optional<Quantite> portion = saisie.portion().flatMap(declaree -> portion(commande.locataire(), courante, declaree, erreurs));
        Optional<SourceValeurs> source = saisie.source().filter(texte -> !texte.isBlank())
                .flatMap(texte -> erreurs.champ(() -> new SourceValeurs(texte)));
        Map<Nutriment, BigDecimal> quantites = quantites(saisie, erreurs);
        Optional<ValeursNutritives> valeurs = base.flatMap(lue -> erreurs.champ(() -> new ValeursNutritives(lue, portion, quantites,
                source)));
        erreurs.verifier();
        return enregistrer(courante.definirValeursNutritives(valeurs.orElseThrow(), modification(commande.versionLue(),
                commande.auteur())), commande.versionLue());
    }

    /** La portion n'est vérifiée qu'en unité : sa valeur et sa présence relèvent des valeurs nutritives (domaine). */
    private Optional<Quantite> portion(LocataireId locataire, Denree courante, DefinirValeursNutritivesCommande.PortionSaisie saisie,
                                       ErreursValidation erreurs) {
        Optional<UUID> actuelle = courante.contenu().valeursNutritives().flatMap(ValeursNutritives::portion)
                .map(quantite -> quantite.unite().valeur());
        Optional<UUID> unite = saisie.uniteId().filter(id -> actuelle.filter(id::equals).isPresent()
                || services().references().enVigueur(locataire, ReferencesCatalogue.Usage.UNITES).contains(id));
        if (unite.isEmpty()) {
            erreurs.ajouter("portionUniteId", UNITE_INCONNUE);
            return Optional.empty();
        }
        return Optional.ofNullable(saisie.valeur()).map(valeur -> new Quantite(valeur, new UniteId(unite.get())));
    }

    /** Une seule erreur par motif sur le champ {@code nutriments}, quel que soit le nombre de lignes fautives. */
    private static Map<Nutriment, BigDecimal> quantites(DefinirValeursNutritivesCommande.Saisie saisie, ErreursValidation erreurs) {
        Map<Nutriment, BigDecimal> quantites = new EnumMap<>(Nutriment.class);
        Set<String> motifs = new TreeSet<>();
        for (DefinirValeursNutritivesCommande.NutrimentSaisi saisi : saisie.nutriments()) {
            try {
                Nutriment nutriment = Nutriment.lire(saisi.nutriment());
                if (quantites.containsKey(nutriment)) {
                    motifs.add(NUTRIMENT_EN_DOUBLE);
                }
                quantites.put(nutriment, saisi.quantite());
            } catch (ValidationEchouee refus) {
                refus.erreurs().forEach(erreur -> motifs.add(erreur.code()));
            }
        }
        motifs.forEach(motif -> erreurs.ajouter("nutriments", motif));
        return quantites;
    }
}
