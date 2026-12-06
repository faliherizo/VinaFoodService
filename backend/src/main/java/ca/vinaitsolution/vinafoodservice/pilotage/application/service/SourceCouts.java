package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AxeConsolidation;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Contribution;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.LigneRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.MesureIndicateur;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeRapport;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Coût servi ou pertes de la période du profil (EF-60), par le calcul des rapports de coûts (VF-24, ADR 0128) : mêmes faits, mêmes
 * jours de référence, même règle du montant minimal. Le coût servi se lit par portion — comparable d'une période en cours à une
 * période complète — ; les pertes, en dollars.
 */
public record SourceCouts(CalculRapport calcul, TypeRapport rapport) implements SourceIndicateur {

    public static final String MONTANT = "MONTANT";
    public static final String PORTIONS = "PORTIONS";
    public static final String METS_NON_CHIFFRES = "METS_NON_CHIFFRES";
    public static final String PERTES_NON_VALORISEES = "PERTES_NON_VALORISEES";

    public SourceCouts {
        Objects.requireNonNull(calcul, "calcul");
        Objects.requireNonNull(rapport, "rapport");
    }

    @Override
    public MesureIndicateur mesurer(DemandeMesure demande) {
        ParametresRapport parametres = new ParametresRapport(rapport, demande.profil().periodicite(), new ParametresRapport.Periodes(
                demande.profil().periode(demande.aujourdhui()), demande.profil().periodeComparee(demande.aujourdhui())),
                AxeConsolidation.ORGANISATION, Optional.empty());
        List<FaitRapport> faits = calcul.faits(demande.locataire(), parametres, demande.sites(), demande.aujourdhui());
        Contribution cumul = cumul(faits);
        LigneRapport total = LigneRapport.de(cumul, parametres.estUneComparaison(), false);
        Map<UUID, BigDecimal> parSite = new LinkedHashMap<>();
        faits.stream().collect(Collectors.groupingBy(fait -> fait.origine().siteId(), LinkedHashMap::new, Collectors.toList()))
                .forEach((site, duSite) -> valeur(LigneRapport.de(cumul(duSite), false, false).a())
                        .ifPresent(valeur -> parSite.put(site, valeur)));
        return new MesureIndicateur(new MesureIndicateur.Valeurs(valeur(total.a()), total.b().flatMap(this::valeur),
                total.a().estPartiel()), facteurs(total, cumul.lacunes()), parSite);
    }

    private Optional<BigDecimal> valeur(LigneRapport.Valeurs valeurs) {
        return rapport.estAttribuable() ? valeurs.coutUnitaire() : Optional.of(valeurs.montant());
    }

    private List<MesureIndicateur.Facteur> facteurs(LigneRapport total, Contribution.Lacunes lacunes) {
        if (!rapport.estAttribuable()) {
            return List.of(new MesureIndicateur.Facteur(PERTES_NON_VALORISEES, BigDecimal.valueOf(lacunes.pertesNonValorisees())));
        }
        return List.of(new MesureIndicateur.Facteur(MONTANT, total.a().montant()),
                new MesureIndicateur.Facteur(PORTIONS, new BigDecimal(total.a().quantite().toPlainString())),
                new MesureIndicateur.Facteur(METS_NON_CHIFFRES, BigDecimal.valueOf(lacunes.metsNonChiffres())));
    }

    private static Contribution cumul(List<FaitRapport> faits) {
        return faits.stream().map(FaitRapport::contribution).reduce(Contribution.NULLE, Contribution::plus);
    }
}
