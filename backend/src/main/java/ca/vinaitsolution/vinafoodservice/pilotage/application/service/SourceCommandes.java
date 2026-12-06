package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.port.CommandesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.CommandesSitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.MesureIndicateur;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.function.ToLongFunction;
import java.util.stream.Collectors;

/** Commandes aux fournisseurs (VF-09) à l'instant de la lecture : soumises à la validation, ou envoyées et encore attendues. */
public record SourceCommandes(CommandesPilotage commandes, ToLongFunction<CommandesSitePilotageVue> decompte)
        implements SourceIndicateur {

    public SourceCommandes {
        Objects.requireNonNull(commandes, "commandes");
        Objects.requireNonNull(decompte, "decompte");
    }

    public static SourceCommandes aValider(CommandesPilotage commandes) {
        return new SourceCommandes(commandes, CommandesSitePilotageVue::aValider);
    }

    public static SourceCommandes envoyees(CommandesPilotage commandes) {
        return new SourceCommandes(commandes, CommandesSitePilotageVue::envoyees);
    }

    @Override
    public MesureIndicateur mesurer(DemandeMesure demande) {
        return MesureIndicateur.somme(commandes.commandes(demande.locataire(), demande.sites(), demande.aujourdhui()).stream()
                .filter(site -> decompte.applyAsLong(site) > 0)
                .collect(Collectors.toMap(CommandesSitePilotageVue::siteId, site -> BigDecimal.valueOf(decompte.applyAsLong(site)),
                        BigDecimal::add)), List.of());
    }
}
