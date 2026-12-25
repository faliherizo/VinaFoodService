package ca.vinaitsolution.vinafoodservice.menu.api.mappeur;

import ca.vinaitsolution.vinafoodservice.menu.api.dto.CoutPrevisionnelReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.GabaritMetsReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.ParametresCoutReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.SubstitutionReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.VarianteServieReponse;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CoutPrevisionnelVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.GabaritMetsVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.StrategiesCoutVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CoutConvive;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CoutMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CoutPrevisionnel;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MetsServi;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MontantPrevu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Ponderation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Traduction du coût prévisionnel (EF-11, VF-89) et des variantes servies en réponses de l'API. */
public final class CoutMenuMappeur {

    static final String SANS_VERSION_ACTIVE = "SANS_VERSION_ACTIVE";
    static final String VARIANTE_NON_PREVUE = "VARIANTE_NON_PREVUE";
    static final String COUT_PARTIEL = "COUT_PARTIEL";
    private static final int DECIMALES_PART = 4;

    private CoutMenuMappeur() {
    }

    /** Variantes servies d'un repas, par mets puis par rang croissant. */
    public static List<VarianteServieReponse> variantes(Map<UUID, Map<Integer, UUID>> variantes) {
        return variantes.entrySet().stream().sorted(Map.Entry.comparingByKey())
                .map(entree -> new VarianteServieReponse(entree.getKey(), substitutions(entree.getValue()))).toList();
    }

    public static CoutPrevisionnelReponse cout(CoutPrevisionnelVue vue) {
        CoutPrevisionnel cout = vue.cout();
        MontantPrevu moyenne = cout.moyenneParJour(vue.menus().duree());
        List<CoutPrevisionnelReponse.Jour> jours = cout.jours().entrySet().stream()
                .map(jour -> new CoutPrevisionnelReponse.Jour(jour.getKey(), jour.getValue().arrondi(), jour.getValue().estPartiel(),
                        cout.repasDuJour(jour.getKey()).stream().map(repas -> repas(vue, repas)).toList())).toList();
        List<CoutPrevisionnelReponse.Mets> mets = vue.chiffres().couts().entrySet().stream()
                .map(entree -> new CoutPrevisionnelReponse.Mets(entree.getKey().recette().valeur(),
                        substitutions(entree.getKey().variante().choix()), entree.getValue().coutParPortion(),
                        entree.getValue().estPartiel()))
                .sorted(Comparator.comparing(CoutPrevisionnelReponse.Mets::recetteId)
                        .thenComparingInt(servi -> servi.substitutions().size())
                        .thenComparing(servi -> cleDOrdre(servi.substitutions()))).toList();
        CoutPrevisionnelReponse.Facteurs facteurs = new CoutPrevisionnelReponse.Facteurs(vue.strategie().retenue(),
                cout.repasPonderes(Ponderation.POPULARITE), cout.repasPonderes(Ponderation.PARTS_EGALES));
        return new CoutPrevisionnelReponse(vue.date(), vue.strategie().appliquee(), facteurs, cout.cycle().arrondi(),
                cout.cycle().estPartiel(), moyenne.arrondi(), jours, mets,
                cout.metsIncomplets().stream().map(RecetteId::valeur).sorted().toList());
    }

    /** Clé d'ordre explicite d'une variante : rang sur trois chiffres puis denrée, substitution après substitution. */
    private static String cleDOrdre(List<SubstitutionReponse> substitutions) {
        return substitutions.stream().map(substitution -> String.format(Locale.ROOT, "%03d:%s", substitution.rang(), substitution.denreeId()))
                .collect(Collectors.joining(","));
    }

    private static CoutPrevisionnelReponse.Repas repas(CoutPrevisionnelVue vue, RepasDuCycle repas) {
        CoutConvive convive = vue.cout().repas().get(repas);
        List<MetsServi> servis = vue.menus().servis(repas);
        List<CoutPrevisionnelReponse.Choix> choix = new ArrayList<>();
        for (int rang = 0; rang < servis.size(); rang++) {
            BigDecimal part = rang < convive.parts().size() ? convive.parts().get(rang) : BigDecimal.ZERO;
            choix.add(choix(vue.chiffres(), servis.get(rang), part));
        }
        return new CoutPrevisionnelReponse.Repas(repas.typeRepas().valeur(), convive.montant().arrondi(),
                convive.montant().estPartiel(), convive.ponderation().name(), choix);
    }

    private static CoutPrevisionnelReponse.Choix choix(CoutPrevisionnelVue.Chiffres chiffres, MetsServi servi, BigDecimal part) {
        CoutMets cout = chiffres.couts().get(servi);
        List<SubstitutionReponse> substitutions = substitutions(servi.variante().choix());
        BigDecimal arrondie = part.setScale(DECIMALES_PART, RoundingMode.HALF_UP);
        if (cout == null) {
            String cause = chiffres.variantesNonPrevues().contains(servi) ? VARIANTE_NON_PREVUE : SANS_VERSION_ACTIVE;
            return new CoutPrevisionnelReponse.Choix(servi.recette().valeur(), substitutions, null, true, cause, arrondie);
        }
        return new CoutPrevisionnelReponse.Choix(servi.recette().valeur(), substitutions, cout.coutParPortion(), cout.estPartiel(),
                cout.estPartiel() ? COUT_PARTIEL : null, arrondie);
    }

    /** Gabarit d'un mets ; une denrée que le catalogue ne connaît plus a un nom nul. */
    public static GabaritMetsReponse gabarit(GabaritMetsVue vue) {
        return new GabaritMetsReponse(vue.recetteId(), vue.version(), vue.composantes().stream()
                .map(composante -> new GabaritMetsReponse.Composante(composante.rang(), denree(composante.prevue()),
                        composante.substituts().stream().map(CoutMenuMappeur::denree).toList())).toList());
    }

    public static ParametresCoutReponse parametres(StrategiesCoutVue vue) {
        return new ParametresCoutReponse(vue.retenue().strategie(), vue.retenue().version(), vue.appliquee(), vue.offertes());
    }

    private static GabaritMetsReponse.Denree denree(GabaritMetsVue.Denree denree) {
        return new GabaritMetsReponse.Denree(denree.id(), denree.nom().orElse(null));
    }

    private static List<SubstitutionReponse> substitutions(Map<Integer, UUID> choix) {
        return choix.entrySet().stream().sorted(Map.Entry.comparingByKey())
                .map(entree -> new SubstitutionReponse(entree.getKey(), entree.getValue())).toList();
    }
}
