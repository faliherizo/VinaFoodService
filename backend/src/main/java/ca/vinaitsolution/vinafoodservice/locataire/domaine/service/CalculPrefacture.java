package ca.vinaitsolution.vinafoodservice.locataire.domaine.service;

import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Offre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeModule;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.DetailPrefacture;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.LignePrefacture;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.LigneTaxe;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.Montant;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.TarifOffre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.TaxeAppliquee;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.TypeLigne;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Calcul d'une préfacture (MT-10 c, règle 3, ADR 0021) : abonnement, licences au-delà du quota, un module optionnel actif par
 * ligne ; chaque taxe sur le sous-total, arrondie au cent. Pur et déterministe.
 */
public final class CalculPrefacture {

    private CalculPrefacture() {
    }

    public static DetailPrefacture calculer(Releve releve, List<TaxeAppliquee> taxes) {
        Offre offre = releve.offre();
        TarifOffre tarif = offre.tarif();
        List<LignePrefacture> lignes = new ArrayList<>();
        lignes.add(LignePrefacture.de(TypeLigne.ABONNEMENT, offre.code().valeur(), 1, tarif.abonnement()));
        long enSus = releve.licencesActives() - offre.definition().quota().incluses();
        if (enSus > 0) {
            lignes.add(LignePrefacture.de(TypeLigne.LICENCES_EN_SUS, offre.code().valeur(), enSus, tarif.licenceEnSus()));
        }
        offre.definition().composition().optionnels().stream().filter(releve.modulesActifs()::contains).sorted()
                .map(module -> LignePrefacture.de(TypeLigne.MODULE_OPTIONNEL, module.valeur(), 1, tarif.prixDe(module)))
                .forEach(lignes::add);
        Montant sousTotal = new DetailPrefacture(lignes, List.of()).sousTotal();
        return new DetailPrefacture(lignes, taxes.stream().map(taxe -> new LigneTaxe(taxe, sousTotal.auTaux(taxe.taux()))).toList());
    }

    /** Utilisation relevée au calcul : offre souscrite, licences actives, modules actifs du tenant. */
    public record Releve(Offre offre, long licencesActives, Set<CodeModule> modulesActifs) {

        public Releve {
            Objects.requireNonNull(offre, "offre");
            modulesActifs = Set.copyOf(modulesActifs);
        }
    }
}
