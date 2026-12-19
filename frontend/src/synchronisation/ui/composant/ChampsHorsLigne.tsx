import { useId, type ReactNode } from "react";

interface ProprietesChoix {
  readonly libelle: string;
  readonly valeur: string;
  readonly onChanger: (valeur: string) => void;
  readonly children: ReactNode;
}

/** Liste libellée d'un formulaire hors ligne (cible ≥ 44 px par la feuille de styles). */
export function ChampChoix({ libelle, valeur, onChanger, children }: ProprietesChoix) {
  const id = useId();
  return (
    <div className="champ">
      <label htmlFor={id}>{libelle}</label>
      <select id={id} value={valeur} onChange={(evenement) => { onChanger(evenement.target.value); }}>{children}</select>
    </div>
  );
}

interface ProprietesSaisie {
  readonly libelle: string;
  readonly valeur: string;
  readonly onChanger: (valeur: string) => void;
  readonly type?: "number" | "date" | "text";
  readonly aide?: string;
}

/** Champ libellé d'un formulaire hors ligne ; une quantité ouvre le pavé numérique de la tablette. */
export function ChampSaisie({ libelle, valeur, onChanger, type = "number", aide }: ProprietesSaisie) {
  const id = useId();
  const description = aide === undefined ? undefined : `${id}-aide`;
  return (
    <div className="champ">
      <label htmlFor={id}>{libelle}</label>
      {aide !== undefined && <p id={`${id}-aide`} className="detail-ligne">{aide}</p>}
      {type === "number"
        ? <input id={id} type="number" inputMode="decimal" min="0" step="any" value={valeur} aria-describedby={description}
          onChange={(evenement) => { onChanger(evenement.target.value); }} />
        : <input id={id} type={type} value={valeur} aria-describedby={description}
          onChange={(evenement) => { onChanger(evenement.target.value); }} />}
    </div>
  );
}

/** Erreur de saisie annoncée, puis le bouton d'enregistrement du formulaire. */
export function PiedFormulaire({ erreur, libelle, estBloque }: { readonly erreur: string | null; readonly libelle: string;
  readonly estBloque: boolean }) {
  return (
    <>
      {erreur !== null && <p className="erreur-champ" role="alert">{erreur}</p>}
      <div className="actions"><button type="submit" disabled={estBloque}>{libelle}</button></div>
    </>
  );
}
