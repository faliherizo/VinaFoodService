package ca.vinaitsolution.vinafoodservice.catalogue.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.DefinirConversionsCommande;
import ca.vinaitsolution.vinafoodservice.catalogue.application.port.ReferencesCatalogue;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.entite.Denree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.FacteurConversion;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/**
 * Remplace les conversions d'une denrée vers son unité principale (ADR 0103), sur la version lue (ADR 0040) : chaque unité est en
 * vigueur (ou déjà convertie), une seule fois, avec un facteur admis. Une seule erreur par motif sur le champ {@code conversions}.
 */
public class DefinirConversionsGestionnaire extends EditionDenreeGestionnaire {

    static final String UNITE_INCONNUE = "catalogue.conversion.unite-inconnue";
    static final String EN_DOUBLE = "catalogue.conversion.en-double";

    public DefinirConversionsGestionnaire(Services services) {
        super(services);
    }

    @ModificationConfiguration(domaine = "catalogue.conversion.definir", objet = "denree")
    public VersionAgregat traiter(DefinirConversionsCommande commande) {
        if (commande.conversions().size() > Denree.CONVERSIONS_MAX) {
            throw ValidationEchouee.surLeChamp("conversions", Denree.CONVERSIONS_TROP_NOMBREUSES);
        }
        Denree courante = charger(commande.locataire(), commande.denree());
        Set<UUID> admises = new HashSet<>(services().references().enVigueur(commande.locataire(),
                ReferencesCatalogue.Usage.UNITES));
        courante.contenu().conversions().keySet().forEach(unite -> admises.add(unite.valeur()));
        Map<UniteId, FacteurConversion> conversions = conversions(commande.conversions(), admises);
        return enregistrer(courante.definirConversions(conversions, modification(commande.versionLue(), commande.auteur())),
                commande.versionLue());
    }

    private static Map<UniteId, FacteurConversion> conversions(List<DefinirConversionsCommande.ConversionSaisie> saisies,
                                                               Set<UUID> admises) {
        Map<UniteId, FacteurConversion> conversions = new HashMap<>();
        Set<String> motifs = new TreeSet<>();
        for (DefinirConversionsCommande.ConversionSaisie saisie : saisies) {
            Optional<UniteId> unite = saisie.uniteId().filter(admises::contains).map(UniteId::new);
            Optional<FacteurConversion> facteur = facteur(saisie, motifs);
            if (unite.isEmpty()) {
                motifs.add(UNITE_INCONNUE);
            } else if (conversions.containsKey(unite.get())) {
                motifs.add(EN_DOUBLE);
            } else {
                facteur.ifPresent(lu -> conversions.put(unite.get(), lu));
            }
        }
        if (!motifs.isEmpty()) {
            throw new ValidationEchouee(motifs.stream().map(motif -> new ErreurChamp("conversions", motif)).toList());
        }
        return conversions;
    }

    private static Optional<FacteurConversion> facteur(DefinirConversionsCommande.ConversionSaisie saisie, Set<String> motifs) {
        try {
            return Optional.of(FacteurConversion.deConversion(saisie.facteur()));
        } catch (ValidationEchouee refus) {
            refus.erreurs().forEach(erreur -> motifs.add(erreur.code()));
            return Optional.empty();
        }
    }
}
