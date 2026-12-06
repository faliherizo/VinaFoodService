import { useId, useState } from "react";
import type { useTranslation } from "react-i18next";
import type { FiltresControle, FournisseurControle } from "../../domaine/modele/ControlePrix";
import { decalerSemaine, estSemaineValide } from "../../domaine/regle/controlePrix";

interface Proprietes {
  readonly t: ReturnType<typeof useTranslation>["t"];
  readonly fournisseurs: readonly FournisseurControle[];
  readonly filtres: FiltresControle;
  readonly onChanger: (filtres: FiltresControle) => void;
}

/** Semaine ISO saisie ou parcourue d'une semaine à l'autre ; une saisie mal formée est signalée sans être appliquée. */
function ChoixSemaine({ t, semaine, onChoisir }: { readonly t: Proprietes["t"]; readonly semaine: string;
  readonly onChoisir: (semaine: string) => void }) {
  const id = useId();
  const [saisie, setSaisie] = useState(semaine);
  const [courante, setCourante] = useState(semaine);
  if (courante !== semaine) {
    setCourante(semaine);
    setSaisie(semaine);
  }
  const invalide = !estSemaineValide(saisie);
  const changer = (valeur: string) => {
    setSaisie(valeur);
    if (estSemaineValide(valeur)) onChoisir(valeur);
  };
  return (
    <div className="champ choix-semaine">
      <label htmlFor={id}>{t("controlePrix.filtres.semaine")}</label>
      <div className="semaine-navigation">
        <button type="button" onClick={() => onChoisir(decalerSemaine(semaine, -1))}>{t("controlePrix.filtres.precedente")}</button>
        <input id={id} value={saisie} onChange={(evenement) => changer(evenement.currentTarget.value.trim())} aria-invalid={invalide}
          aria-describedby={`${id}-aide${invalide ? ` ${id}-erreur` : ""}`} inputMode="text" size={9} />
        <button type="button" onClick={() => onChoisir(decalerSemaine(semaine, 1))}>{t("controlePrix.filtres.suivante")}</button>
      </div>
      <p id={`${id}-aide`} className="aide">{t("controlePrix.filtres.aideSemaine")}</p>
      {invalide && <p id={`${id}-erreur`} className="erreur-champ">{t("controlePrix.filtres.semaineInvalide")}</p>}
    </div>
  );
}

/** Filtres de la maquette 17 : semaine, fournisseur, « Écarts seulement ». */
export function FiltresControlePrix({ t, fournisseurs, filtres, onChanger }: Proprietes) {
  const idFournisseur = useId();
  return (
    <div className="filtres-controle">
      <ChoixSemaine t={t} semaine={filtres.semaine} onChoisir={(semaine) => onChanger({ ...filtres, semaine })} />
      <div className="champ">
        <label htmlFor={idFournisseur}>{t("controlePrix.filtres.fournisseur")}</label>
        <select id={idFournisseur} value={filtres.fournisseurId}
          onChange={(evenement) => onChanger({ ...filtres, fournisseurId: evenement.currentTarget.value })}>
          <option value="">{t("controlePrix.filtres.tous")}</option>
          {fournisseurs.map((fournisseur) => <option key={fournisseur.id} value={fournisseur.id}>{fournisseur.nom}</option>)}
        </select>
      </div>
      <label className="case">
        <input type="checkbox" checked={filtres.ecartsSeulement}
          onChange={(evenement) => onChanger({ ...filtres, ecartsSeulement: evenement.currentTarget.checked })} />
        {t("controlePrix.filtres.ecartsSeulement")}
      </label>
    </div>
  );
}
