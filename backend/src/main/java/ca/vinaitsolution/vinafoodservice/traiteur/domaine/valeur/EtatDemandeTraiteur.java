package ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur;

import java.util.Set;

/**
 * Cycle de vie d'une demande de traiteur (EF-57, BPMN P7) : invariant du domaine. Une demande soumise est examinée par le chef, qui
 * l'accepte, la refuse ou demande une précision ; le résident modifie une demande encore en examen ou annule une demande qui n'est
 * ni refusée ni servie ; une demande acceptée est servie, ce qui la sort de l'inventaire. Refusée, servie et annulée sont finales.
 */
public enum EtatDemandeTraiteur {
    SOUMISE,
    PRECISION_DEMANDEE,
    ACCEPTEE,
    REFUSEE,
    SERVIE,
    ANNULEE;

    private static final Set<EtatDemandeTraiteur> MODIFIABLES = Set.of(SOUMISE, PRECISION_DEMANDEE);
    private static final Set<EtatDemandeTraiteur> ANNULABLES = Set.of(SOUMISE, PRECISION_DEMANDEE, ACCEPTEE);

    /** Le résident peut-il encore modifier sa demande ? */
    public boolean estModifiable() {
        return MODIFIABLES.contains(this);
    }

    /** Le résident peut-il encore annuler sa demande ? */
    public boolean estAnnulable() {
        return ANNULABLES.contains(this);
    }

    /** Le chef peut-il refuser la demande ? Une demande en attente d'une précision peut l'être, faute de réponse. */
    public boolean estRefusable() {
        return MODIFIABLES.contains(this);
    }
}
