package ca.vinaitsolution.vinafoodservice.recette.infrastructure.integration.adaptateur;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.RepertoireDenrees;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.DenreeRepertorieeVue;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CibleReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ColonneRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.GabaritRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.OptionsRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.VerdictRepriseVue;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.ActiverBrouillonCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.CreerRecetteCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.ModifierBrouillonCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.ActiverBrouillonGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.CreerRecetteGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.ModifierBrouillonGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.critere.CriteresRecettes;
import ca.vinaitsolution.vinafoodservice.recette.application.port.RecetteLecture;
import ca.vinaitsolution.vinafoodservice.recette.application.port.ReferencesRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.ReferenceRecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.integration.ControleRecettes;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Reprise des recettes du bottin (VF-29, EF-59 ; ADR 0136) : une ligne par ingrédient ou par étape, les lignes d'une même recette
 * portant le même nom de mets (clé naturelle, comparée sans casse ni espaces répétés comme l'unicité du bottin). Une recette se
 * reprend entière ou pas du tout : une ligne fautive rejette toutes les siennes. Un mets déjà au bottin est déjà présent ; les
 * autres sont créés par les commandes publiées du bottin (VF-04) : recette, brouillon complet, puis activation si le lot le
 * demande — chacune contrôle sa permission et se journalise.
 */
public class RepriseRecettesAdaptateur implements CibleReprise {

    static final String TYPE = "recettes";
    static final GabaritRepriseVue GABARIT = new GabaritRepriseVue(TYPE, 3, List.of(
            new ColonneRepriseVue(ControleRecettes.RECETTE, "recipe", true), new ColonneRepriseVue(ControleRecettes.TYPE_PLAT,
                    "dish_type", true), new ColonneRepriseVue(ControleRecettes.PORTIONS, "portions", true),
            new ColonneRepriseVue(ControleRecettes.DENREE, "item", false), new ColonneRepriseVue(ControleRecettes.QUANTITE,
                    "quantity", false), new ColonneRepriseVue(ControleRecettes.UNITE, "unit", false),
            new ColonneRepriseVue(ControleRecettes.ETAPE, "step", false)), ControleRecettes.RECETTE);
    /** Recherche d'un mets par son nom : les homonymes proches d'un nom ne dépassent pas une page. */
    private static final Pagination HOMONYMES = new Pagination(1, Pagination.TAILLE_MAXIMALE);

    private final Sources sources;
    private final Commandes commandes;

    /** Référentiels du bottin, denrées du catalogue par code et recettes du bottin. */
    public record Sources(ReferencesRecette references, RepertoireDenrees denrees, RecetteLecture recettes) {
    }

    /** Commandes publiées du bottin : création, brouillon, activation. */
    public record Commandes(CreerRecetteGestionnaire creer, ModifierBrouillonGestionnaire modifier, ActiverBrouillonGestionnaire activer) {
    }

    public RepriseRecettesAdaptateur(Sources sources, Commandes commandes) {
        this.sources = sources;
        this.commandes = commandes;
    }

    @Override
    public GabaritRepriseVue gabarit() {
        return GABARIT;
    }

    @Override
    public List<VerdictRepriseVue> valider(LocataireId locataire, List<LigneRepriseVue> lignes, OptionsRepriseVue options) {
        return controle(locataire, lignes, options.activer()).verdicts(lignes);
    }

    @Override
    public List<VerdictRepriseVue> appliquer(LocataireId locataire, List<LigneRepriseVue> lignes, OptionsRepriseVue options, Acteur auteur) {
        ControleRecettes controle = controle(locataire, lignes, options.activer());
        controle.aCreer().forEach(recette -> creer(locataire, recette, options.activer(), auteur));
        return controle.verdicts(lignes).stream().map(verdict -> verdict.statut() == VerdictRepriseVue.Statut.A_APPLIQUER
                ? VerdictRepriseVue.appliquee(verdict.numero(), verdict.cle()) : verdict).toList();
    }

    private void creer(LocataireId locataire, ControleRecettes.RecetteLue recette, boolean activer, Acteur auteur) {
        RecetteId id = commandes.creer().traiter(new CreerRecetteCommande(locataire, CreerRecetteCommande.fiche(recette.nom(),
                Optional.of(recette.typePlat())), Optional.of(recette.portions()), auteur));
        VersionAgregat creee = new VersionAgregat(sources.recettes().recette(locataire, id).orElseThrow().version());
        VersionAgregat brouillon = commandes.modifier().traiter(new ModifierBrouillonCommande(locataire, id,
                new ModifierBrouillonCommande.Saisie(new ModifierBrouillonCommande.Portionnement(Optional.of(recette.portions()),
                        Optional.empty(), Optional.empty(), Optional.empty()),
                        new ModifierBrouillonCommande.Cuisson(Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty()),
                        new ModifierBrouillonCommande.Maintien(Optional.empty(), Optional.empty(), Optional.empty()),
                        new ModifierBrouillonCommande.Lignes(recette.ingredients(), recette.etapes(), List.of())), creee, auteur));
        if (activer) {
            commandes.activer().traiter(new ActiverBrouillonCommande(locataire, id, brouillon, auteur));
        }
    }

    private ControleRecettes controle(LocataireId locataire, List<LigneRepriseVue> lignes, boolean activer) {
        Set<String> codes = lignes.stream().map(ligne -> ligne.valeur(ControleRecettes.DENREE).toUpperCase(Locale.ROOT))
                .filter(code -> !code.isEmpty()).collect(Collectors.toSet());
        ControleRecettes.Referentiels referentiels = new ControleRecettes.Referentiels(
                parCode(locataire, ReferencesRecette.Usage.TYPES_PLAT), parCode(locataire, ReferencesRecette.Usage.UNITES),
                sources.denrees().parCodes(locataire, codes).stream().collect(Collectors.toMap(DenreeRepertorieeVue::code,
                        denree -> denree, (premiere, seconde) -> premiere)));
        return ControleRecettes.controler(lignes, referentiels, activer, nom -> existe(locataire, nom));
    }

    private boolean existe(LocataireId locataire, String cle) {
        return sources.recettes().recettes(locataire, new CriteresRecettes(Optional.of(cle), Optional.empty(), Optional.empty(),
                Optional.empty()), HOMONYMES).elements().stream().anyMatch(recette -> ControleRecettes.cle(recette.identification().nom())
                .equals(cle));
    }

    private Map<String, UUID> parCode(LocataireId locataire, ReferencesRecette.Usage usage) {
        return sources.references().valeurs(locataire, usage).stream().filter(ReferenceRecetteVue::estEnVigueur).collect(Collectors
                .toMap(valeur -> valeur.code().toUpperCase(Locale.ROOT), ReferenceRecetteVue::id, (premier, second) -> premier));
    }
}
