package ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.integration.adaptateur;

import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.CreerDenreeCommande;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.gestionnaire.CreerDenreeGestionnaire;
import ca.vinaitsolution.vinafoodservice.catalogue.application.port.ReferencesCatalogue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.port.RepertoireDenrees;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.DenreeRepertorieeVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ReferenceVue;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.CodeDenree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.NomDenree;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CibleReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ColonneRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ErreurRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.GabaritRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.OptionsRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.VerdictRepriseVue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Reprise des denrées du catalogue (VF-29, EF-59 ; ADR 0136) : une ligne par denrée, clé naturelle = code produit. Catégorie et
 * unité principale se désignent par le code de leur valeur en vigueur dans les catalogues que le tenant a désignés. Une denrée dont
 * le code existe déjà n'est ni créée ni modifiée (déjà présente) ; les autres sont créées par la commande publiée du catalogue,
 * qui contrôle la permission d'écrire et journalise chaque création.
 */
public class RepriseDenreesAdaptateur implements CibleReprise {

    static final String TYPE = "denrees";
    static final String CODE = "code";
    static final String NOM = "nom";
    static final String CATEGORIE = "categorie";
    static final String UNITE = "unite_principale";
    static final String DOUBLON = "integration.reprise.doublon";
    static final String CATEGORIE_INCONNUE = "catalogue.denree.categorie-inconnue";
    static final String UNITE_INCONNUE = "catalogue.denree.unite-inconnue";
    private static final GabaritRepriseVue GABARIT = new GabaritRepriseVue(TYPE, 1, List.of(
            new ColonneRepriseVue(CODE, "code", true), new ColonneRepriseVue(NOM, "name", true),
            new ColonneRepriseVue(CATEGORIE, "category", true), new ColonneRepriseVue(UNITE, "main_unit", true)), CODE);

    private final ReferencesCatalogue references;
    private final RepertoireDenrees repertoire;
    private final CreerDenreeGestionnaire creation;

    public RepriseDenreesAdaptateur(ReferencesCatalogue references, RepertoireDenrees repertoire, CreerDenreeGestionnaire creation) {
        this.references = references;
        this.repertoire = repertoire;
        this.creation = creation;
    }

    @Override
    public GabaritRepriseVue gabarit() {
        return GABARIT;
    }

    @Override
    public List<VerdictRepriseVue> valider(LocataireId locataire, List<LigneRepriseVue> lignes, OptionsRepriseVue options) {
        return controler(locataire, lignes).stream().map(Controle::verdict).toList();
    }

    @Override
    public List<VerdictRepriseVue> appliquer(LocataireId locataire, List<LigneRepriseVue> lignes, OptionsRepriseVue options, Acteur auteur) {
        return controler(locataire, lignes).stream().map(controle -> {
            VerdictRepriseVue verdict = controle.verdict();
            if (verdict.statut() != VerdictRepriseVue.Statut.A_APPLIQUER) {
                return verdict;
            }
            creation.traiter(new CreerDenreeCommande(locataire, controle.code(), controle.nom(), Optional.of(controle.categorie()),
                    Optional.of(controle.unite()), auteur));
            return VerdictRepriseVue.appliquee(verdict.numero(), verdict.cle());
        }).toList();
    }

    private List<Controle> controler(LocataireId locataire, List<LigneRepriseVue> lignes) {
        Referentiels referentiels = new Referentiels(codes(locataire, ReferencesCatalogue.Usage.CATEGORIES),
                codes(locataire, ReferencesCatalogue.Usage.UNITES), repertoire.parCodes(locataire, lignes.stream()
                        .map(ligne -> ligne.valeur(CODE).toUpperCase(Locale.ROOT)).filter(code -> !code.isEmpty())
                        .collect(Collectors.toSet())).stream().map(DenreeRepertorieeVue::code).collect(Collectors.toSet()));
        Set<String> vus = new HashSet<>();
        return lignes.stream().map(ligne -> controle(ligne, referentiels, vus)).toList();
    }

    private static Controle controle(LigneRepriseVue ligne, Referentiels referentiels, Set<String> vus) {
        List<ErreurRepriseVue> erreurs = new ArrayList<>(ligne.erreursLecture());
        Optional<CodeDenree> code = ErreurRepriseVue.lire(erreurs, CODE, () -> new CodeDenree(ligne.valeur(CODE)));
        ErreurRepriseVue.lire(erreurs, NOM, () -> new NomDenree(ligne.valeur(NOM)));
        Optional<UUID> categorie = reference(ligne.valeur(CATEGORIE), referentiels.categories());
        if (categorie.isEmpty()) {
            erreurs.add(ErreurRepriseVue.surLaColonne(CATEGORIE, CATEGORIE_INCONNUE));
        }
        Optional<UUID> unite = reference(ligne.valeur(UNITE), referentiels.unites());
        if (unite.isEmpty()) {
            erreurs.add(ErreurRepriseVue.surLaColonne(UNITE, UNITE_INCONNUE));
        }
        String cle = code.map(CodeDenree::valeur).orElse(ligne.valeur(CODE));
        if (code.isPresent() && !vus.add(cle)) {
            erreurs.add(ErreurRepriseVue.surLaColonne(CODE, DOUBLON));
        }
        VerdictRepriseVue.Statut sinon = referentiels.existants().contains(cle) ? VerdictRepriseVue.Statut.INCHANGEE
                : VerdictRepriseVue.Statut.A_APPLIQUER;
        return new Controle(VerdictRepriseVue.selon(ligne.numero(), cle, erreurs, sinon), ligne.valeur(CODE), ligne.valeur(NOM),
                categorie.orElse(null), unite.orElse(null));
    }

    private Map<String, UUID> codes(LocataireId locataire, ReferencesCatalogue.Usage usage) {
        return references.valeurs(locataire, usage).stream().filter(ReferenceVue::estEnVigueur)
                .collect(Collectors.toMap(valeur -> valeur.code().toUpperCase(Locale.ROOT), ReferenceVue::id, (premier, second) -> premier));
    }

    private static Optional<UUID> reference(String code, Map<String, UUID> parCode) {
        return Optional.ofNullable(parCode.get(code.toUpperCase(Locale.ROOT)));
    }

    /** Catégories et unités en vigueur par code, et codes des denrées déjà au catalogue. */
    private record Referentiels(Map<String, UUID> categories, Map<String, UUID> unites, Set<String> existants) {
    }

    /** Verdict d'une ligne et, si elle est à appliquer, ce que la commande de création recevra. */
    private record Controle(VerdictRepriseVue verdict, String code, String nom, UUID categorie, UUID unite) {
    }
}
