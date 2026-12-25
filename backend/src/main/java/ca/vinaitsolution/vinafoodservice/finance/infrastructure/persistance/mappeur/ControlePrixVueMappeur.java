package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.finance.application.vue.DemandeDetailVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.DemandeVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ParametresControleVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.DemandeAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Justification;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ReponseFournisseur;

import java.math.BigDecimal;
import java.util.Optional;

/** Agrégats du contrôle des prix → vues de lecture (ADR 0003). */
public final class ControlePrixVueMappeur {

    private ControlePrixVueMappeur() {
    }

    /**
     * Demande listée ; le numéro de la facture et le nom du fournisseur viennent de la facture d'origine, le montant de l'en-tête
     * enregistré (une demande listée est relue sans ses lignes).
     */
    public static DemandeVue demande(DemandeAjustement demande, Facture facture, BigDecimal montant) {
        DemandeAjustement.Origine origine = demande.entete().origine();
        Acte preparation = demande.contenu().preparation();
        return new DemandeVue(demande.id().valeur(), demande.entete().numero().valeur(), demande.entete().nature(), demande.etat(),
                new DemandeVue.Destinataire(origine.fournisseur().valeur(), facture.fournisseurNom(), origine.site().valeur()),
                new DemandeVue.Facture(origine.facture().valeur(), facture.numero()),
                new DemandeVue.Montant(montant, demande.entete().devise().code()),
                new DemandeVue.Preparation(preparation.par().sujet(), preparation.le()), demande.revision().version().numero());
    }

    /** Numéro de la facture d'origine et nom retenu de son fournisseur. */
    public record Facture(String numero, String fournisseurNom) {
    }

    /** Demande en détail : lignes figées et leurs facteurs, actes. */
    public static DemandeDetailVue detail(DemandeAjustement demande, Facture facture) {
        DemandeAjustement.Suivi suivi = demande.suivi();
        return new DemandeDetailVue(demande(demande, facture, demande.montant()), demande.contenu().motif().valeur(),
                demande.contenu().lignes().stream().map(ligne -> new DemandeDetailVue.Ligne(ligne.denree().valeur(), ligne.designation(),
                        ligne.montant(), ligne.facteurs())).toList(),
                new DemandeDetailVue.Actes(suivi.emission().map(ControlePrixVueMappeur::acte),
                        suivi.reponse().map(ControlePrixVueMappeur::reponse), suivi.reglement().map(ControlePrixVueMappeur::acte)));
    }

    private static DemandeDetailVue.Acte acte(Acte acte) {
        return new DemandeDetailVue.Acte(acte.par().sujet(), acte.le());
    }

    private static DemandeDetailVue.Reponse reponse(ReponseFournisseur reponse) {
        return new DemandeDetailVue.Reponse(acte(reponse.acte()), reponse.estAcceptee(),
                reponse.motifRefus().map(Justification::valeur), reponse.canal().name(), reponse.montantAccepte());
    }

    public static ParametresControleVue parametres(ParametresControle parametres) {
        Optional<BigDecimal> seuil = parametres.seuil().montant();
        return new ParametresControleVue(parametres.tolerance().pourcentage(), parametres.tolerance().montant(), seuil,
                parametres.reponseDemandes().name(), parametres.revision().version().numero());
    }
}
