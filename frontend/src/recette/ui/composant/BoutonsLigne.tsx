import { useTranslation } from "react-i18next";

interface Proprietes {
  /** Noms accessibles complets (« Monter l'ingrédient 2 ») ; le texte visible (« Monter ») en est le début (2.5.3). */
  readonly noms: { readonly monter?: string; readonly descendre?: string; readonly retirer: string };
  readonly rang: number;
  readonly nombre: number;
  readonly onDeplacer?: (decalage: -1 | 1) => void;
  readonly onRetirer: () => void;
}

/** Commandes d'une ligne de liste : réordonner par boutons (aucun glisser-déposer, 2.5.7) et retirer. */
export function BoutonsLigne({ noms, rang, nombre, onDeplacer, onRetirer }: Proprietes) {
  const { t } = useTranslation();
  return (
    <div className="actions actions-ligne">
      {onDeplacer !== undefined && (
        <>
          <button type="button" aria-label={noms.monter} disabled={rang === 0} onClick={() => { onDeplacer(-1); }}>
            {t("recette.brouillon.monter")}
          </button>
          <button type="button" aria-label={noms.descendre} disabled={rang === nombre - 1} onClick={() => { onDeplacer(1); }}>
            {t("recette.brouillon.descendre")}
          </button>
        </>
      )}
      <button type="button" className="destructeur" aria-label={noms.retirer} onClick={onRetirer}>{t("recette.brouillon.retirer")}</button>
    </div>
  );
}
