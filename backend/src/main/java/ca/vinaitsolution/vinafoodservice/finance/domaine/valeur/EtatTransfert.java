package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

/**
 * Cycle d'un transfert intersites (VF-23, maquette 19) : envoyé au-delà du seuil, il attend l'approbation ; approuvé ou sous le
 * seuil, il sort de l'inventaire de l'émetteur et voyage ; le bénéficiaire le reçoit (charge interne) ; refusé, rien n'a bougé ;
 * annulé en transit (VF-58), il est revenu à l'inventaire de l'émetteur, sans charge interne.
 */
public enum EtatTransfert {
    A_APPROUVER,
    EN_TRANSIT,
    RECU,
    REFUSE,
    ANNULE
}
