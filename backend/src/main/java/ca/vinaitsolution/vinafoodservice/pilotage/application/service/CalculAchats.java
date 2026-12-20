package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresFenetre;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AchatsPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ProductionPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AchatPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.RapportTropVaste;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periode;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ValeurPeriode;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Faits du rapport des achats (VF-51) : montants reçus de chaque période — réceptions attestées livrées dans la période, au prix de
 * la réception (substitution comprise) —, par site, fournisseur et denrée. Une lecture qui dépasse sa borne est refusée (422).
 */
public record CalculAchats(AchatsPilotage achats) implements CalculFaits {

    public CalculAchats {
        Objects.requireNonNull(achats, "achats");
    }

    @Override
    public CalculRapport.Faits expliques(LocataireId locataire, ParametresRapport parametres, Set<UUID> sites, LocalDate aujourdhui) {
        Stream<FaitRapport> a = faits(locataire, sites, parametres.a(), false);
        Stream<FaitRapport> b = parametres.b().map(periode -> faits(locataire, sites, periode, true)).orElseGet(Stream::empty);
        return new CalculRapport.Faits(Stream.concat(a, b).toList(), 0);
    }

    private Stream<FaitRapport> faits(LocataireId locataire, Set<UUID> sites, Periode periode, boolean enB) {
        if (sites.isEmpty()) {
            return Stream.empty();
        }
        List<AchatPilotageVue> lus = achats.achats(locataire, new CriteresFenetre(sites, periode));
        if (lus.size() > ProductionPilotage.FAITS_MAX) {
            throw new RapportTropVaste();
        }
        return lus.stream().map(achat -> fait(achat, enB));
    }

    private static FaitRapport fait(AchatPilotageVue achat, boolean enB) {
        FaitRapport.Achat provenance = new FaitRapport.Achat(achat.provenance().fournisseurId(), achat.provenance().familleId());
        return new FaitRapport(new FaitRapport.Origine(achat.siteId(), Optional.empty(), achat.denree().id(), Optional.of(provenance)),
                achat.denree().nom(), ValeurPeriode.montant(achat.montant()).contribution(enB));
    }
}
