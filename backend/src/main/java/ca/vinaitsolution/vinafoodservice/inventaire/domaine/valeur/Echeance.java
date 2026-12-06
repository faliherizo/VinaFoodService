package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

/**
 * Échéance d'une date de péremption ou d'une date limite d'utilisation, vue d'un jour : dépassée (avant ce jour) ou proche (au plus
 * tard ce jour plus le délai d'échéance du tenant). Les alertes elles-mêmes relèvent de VF-14.
 */
public enum Echeance {
    DEPASSEE,
    PROCHE
}
