import { useId } from "react";
import type { useTranslation } from "react-i18next";
import type { FiltresBudgets as Filtres, Frequence, ReferencesBudgets } from "../../domaine/modele/Budgets";

interface Proprietes {
  readonly t: ReturnType<typeof useTranslation>["t"];
  readonly references: ReferencesBudgets;
  readonly filtres: Filtres;
  readonly onChanger: (filtres: Filtres) => void;
}

/** Exercices proposés : deux passés, le courant et le suivant (celui qu'on prépare). */
function exercices(courant: number): readonly number[] {
  return [courant + 1, courant, courant - 1, courant - 2];
}

/** Filtres de la maquette 18 : exercice, site, prestataire (absent d'une portée limitée à ses sites), fréquence de consolidation. */
export function FiltresBudgets({ t, references, filtres, onChanger }: Proprietes) {
  const id = useId();
  return (
    <div className="filtres-controle">
      <div className="champ">
        <label htmlFor={`${id}-exercice`}>{t("budgets.filtres.exercice")}</label>
        <select id={`${id}-exercice`} value={filtres.exercice}
          onChange={(evenement) => onChanger({ ...filtres, exercice: Number(evenement.currentTarget.value) })}>
          {exercices(references.exerciceCourant).map((annee) => <option key={annee} value={annee}>{annee}</option>)}
        </select>
      </div>
      <div className="champ">
        <label htmlFor={`${id}-site`}>{t("budgets.filtres.site")}</label>
        <select id={`${id}-site`} value={filtres.siteId} onChange={(evenement) => onChanger({ ...filtres, siteId: evenement.currentTarget.value })}>
          <option value="">{t("budgets.filtres.tousSites")}</option>
          {references.sites.map((site) => <option key={site.id} value={site.id}>{site.nom}</option>)}
        </select>
      </div>
      {!references.porteeLimitee && (
        <div className="champ">
          <label htmlFor={`${id}-prestataire`}>{t("budgets.filtres.prestataire")}</label>
          <select id={`${id}-prestataire`} value={filtres.prestataireId}
            onChange={(evenement) => onChanger({ ...filtres, prestataireId: evenement.currentTarget.value })}>
            <option value="">{t("budgets.filtres.tous")}</option>
            {references.prestataires.map((prestataire) => <option key={prestataire.id} value={prestataire.id}>{prestataire.nom}</option>)}
          </select>
        </div>
      )}
      <div className="champ">
        <label htmlFor={`${id}-frequence`}>{t("budgets.filtres.frequence")}</label>
        <select id={`${id}-frequence`} value={filtres.frequence}
          onChange={(evenement) => onChanger({ ...filtres, frequence: evenement.currentTarget.value as Frequence })}>
          {references.frequences.map((frequence) => <option key={frequence} value={frequence}>{t(`budgets.frequence.${frequence}`)}</option>)}
        </select>
      </div>
    </div>
  );
}
