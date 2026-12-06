package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.port.InventairePilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.EtatInventairePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.MesureIndicateur;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/** Valeur de l'inventaire des sites à l'instant de la lecture (EF-31, coût moyen pondéré, ADR 0124) ; facteur : denrées en stock. */
public record SourceValeurInventaire(InventairePilotage inventaire) implements SourceIndicateur {

    public static final String DENREES_EN_STOCK = "DENREES_EN_STOCK";

    public SourceValeurInventaire {
        Objects.requireNonNull(inventaire, "inventaire");
    }

    @Override
    public MesureIndicateur mesurer(DemandeMesure demande) {
        List<EtatInventairePilotageVue> etats = inventaire.etats(demande.locataire(), demande.sites());
        long denrees = etats.stream().mapToLong(EtatInventairePilotageVue::nombreDenrees).sum();
        return MesureIndicateur.somme(etats.stream().collect(Collectors.toMap(EtatInventairePilotageVue::siteId,
                EtatInventairePilotageVue::valeur, BigDecimal::add)), List.of(new MesureIndicateur.Facteur(DENREES_EN_STOCK,
                BigDecimal.valueOf(denrees))));
    }
}
