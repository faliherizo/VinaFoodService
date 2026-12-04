package ca.vinaitsolution.vinafoodservice.catalogue.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.ModifierDenreeCommande;
import ca.vinaitsolution.vinafoodservice.catalogue.application.port.ReferencesCatalogue;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.entite.Denree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.AllergeneId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.CategorieId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.CodeDenree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.NomDenree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.PresenceAllergene;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/**
 * Modifie le code, le nom, la catégorie et les allergènes d'une denrée (EF-29), sur la version lue (ADR 0040). Une catégorie ou un
 * allergène retiré du catalogue désigné reste admis s'il était déjà celui de la denrée ; tout nouveau choix doit être en vigueur.
 */
public class ModifierDenreeGestionnaire extends EditionDenreeGestionnaire {

    static final String ALLERGENE_INCONNU = "catalogue.allergene.inconnu";
    static final String ALLERGENE_EN_DOUBLE = "catalogue.allergene.en-double";

    public ModifierDenreeGestionnaire(Services services) {
        super(services);
    }

    @ModificationConfiguration(domaine = "catalogue.denree.modifier", objet = "denree")
    public VersionAgregat traiter(ModifierDenreeCommande commande) {
        Denree courante = charger(commande.locataire(), commande.denree());
        ModifierDenreeCommande.Saisie saisie = commande.saisie();
        Denree.Fiche actuelle = courante.contenu().fiche();
        ErreursValidation erreurs = new ErreursValidation();
        Optional<CodeDenree> code = erreurs.champ(() -> new CodeDenree(saisie.code()));
        Optional<NomDenree> nom = erreurs.champ(() -> new NomDenree(saisie.nom()));
        Set<UUID> categories = services().references().enVigueur(commande.locataire(), ReferencesCatalogue.Usage.CATEGORIES);
        Optional<UUID> categorie = saisie.categorieId()
                .filter(id -> categories.contains(id) || id.equals(actuelle.categorie().valeur()));
        if (categorie.isEmpty()) {
            erreurs.ajouter("categorieId", CreerDenreeGestionnaire.CATEGORIE_INCONNUE);
        }
        Map<AllergeneId, PresenceAllergene> allergenes = allergenes(commande, actuelle, erreurs);
        erreurs.verifier();
        Denree.Fiche fiche = new Denree.Fiche(code.orElseThrow(), nom.orElseThrow(), new CategorieId(categorie.orElseThrow()), allergenes);
        return enregistrer(courante.modifier(fiche, modification(commande.versionLue(), commande.auteur())), commande.versionLue());
    }

    /** Une seule erreur par motif sur le champ {@code allergenes}, quel que soit le nombre de lignes fautives. */
    private Map<AllergeneId, PresenceAllergene> allergenes(ModifierDenreeCommande commande, Denree.Fiche actuelle,
                                                           ErreursValidation erreurs) {
        Set<UUID> enVigueur = services().references().enVigueur(commande.locataire(), ReferencesCatalogue.Usage.ALLERGENES);
        Map<AllergeneId, PresenceAllergene> declares = new HashMap<>();
        Set<String> motifs = new TreeSet<>();
        for (ModifierDenreeCommande.AllergeneSaisi saisi : commande.saisie().allergenes()) {
            Optional<AllergeneId> allergene = saisi.allergeneId().map(AllergeneId::new)
                    .filter(id -> enVigueur.contains(id.valeur()) || actuelle.allergenes().containsKey(id));
            Optional<PresenceAllergene> presence = lirePresence(saisi.presence(), motifs);
            if (allergene.isEmpty()) {
                motifs.add(ALLERGENE_INCONNU);
            } else if (declares.containsKey(allergene.get())) {
                motifs.add(ALLERGENE_EN_DOUBLE);
            } else {
                presence.ifPresent(lue -> declares.put(allergene.get(), lue));
            }
        }
        motifs.forEach(motif -> erreurs.ajouter("allergenes", motif));
        return declares;
    }

    private static Optional<PresenceAllergene> lirePresence(String texte, Set<String> motifs) {
        try {
            return Optional.of(PresenceAllergene.lire(texte));
        } catch (ValidationEchouee refus) {
            refus.erreurs().forEach(erreur -> motifs.add(erreur.code()));
            return Optional.empty();
        }
    }
}
