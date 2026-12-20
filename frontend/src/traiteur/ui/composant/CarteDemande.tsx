import { useId } from "react";
import { useTranslation } from "react-i18next";
import type { MaDemande, Reference } from "../../domaine/modele/Traiteur";
import { libelleReference, momentLisible, peutAnnuler, peutModifier, peutRetirerAvis } from "../../domaine/regle/traiteur";

interface Proprietes {
  readonly demande: MaDemande;
  readonly typesTraiteur: readonly Reference[];
  readonly onModifier: (demande: MaDemande, commande: HTMLElement) => void;
  readonly onAnnuler: (demande: MaDemande, commande: HTMLElement) => void;
  readonly onRetirerAvis: (demande: MaDemande) => void;
  readonly retraitEnCours: boolean;
}

/**
 * Carte d'une demande du résident : objet, date et lieu, état écrit (1.4.1), message ou motif du chef, adresse où il est avisé et son
 * retrait (ADR 0171).
 */
export function CarteDemande({ demande, typesTraiteur, onModifier, onAnnuler, onRetirerAvis, retraitEnCours }: Proprietes) {
  const { t, i18n } = useTranslation();
  const titre = useId();
  const type = libelleReference(typesTraiteur, demande.typeTraiteurId, i18n.language);
  const objet = t("traiteur.carte.objet", { type, personnes: demande.personnes });
  return (
    <article aria-labelledby={titre} className="carte-demande">
      <h2 id={titre}>{objet}</h2>
      <p>{t("traiteur.carte.moment", { moment: momentLisible(demande.date, demande.heure, i18n.language), lieu: demande.lieu,
        site: demande.nomSite })}</p>
      <p><span className="pastille">{t(`traiteur.etat.${demande.etat}`)}</span></p>
      {demande.message !== null && <p>{t(`traiteur.carte.message.${demande.etat}`, { message: demande.message })}</p>}
      {demande.courrielAvis !== null && <p>{t("traiteur.carte.avis", { courriel: demande.courrielAvis })}</p>}
      <div className="actions">
        {peutModifier(demande.etat) && (
          <button type="button" onClick={(evenement) => { onModifier(demande, evenement.currentTarget); }}>
            {t("traiteur.carte.modifier", { objet })}
          </button>
        )}
        {peutAnnuler(demande.etat) && (
          <button type="button" className="destructeur" onClick={(evenement) => { onAnnuler(demande, evenement.currentTarget); }}>
            {t("traiteur.carte.annuler", { objet })}
          </button>
        )}
        {peutRetirerAvis(demande.etat, demande.courrielAvis) && (
          <button type="button" disabled={retraitEnCours} onClick={() => { onRetirerAvis(demande); }}>
            {t("traiteur.carte.retirerAvis", { objet })}
          </button>
        )}
      </div>
    </article>
  );
}
