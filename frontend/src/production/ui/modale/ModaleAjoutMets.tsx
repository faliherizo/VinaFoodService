import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useMetsProduction } from "../../application/cas-utilisation/useProduction";
import type { Mets } from "../../domaine/modele/Production";

/** Lignes au plus d'un repas (le serveur refuse au-delà). */
export const LIGNES_MAXIMUM = 30;

interface Proprietes {
  readonly repas: string;
  readonly dejaChoisis: readonly string[];
  readonly onAjouter: (mets: Mets) => void;
  readonly onFermer: () => void;
}

/** Ajout d'un mets du bottin à la production d'un repas ; un mets déjà présent ne se propose plus, ni au-delà de 30 lignes. */
export function ModaleAjoutMets({ repas, dejaChoisis, onAjouter, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const mets = useMetsProduction(page);
  const estPlein = dejaChoisis.length >= LIGNES_MAXIMUM;
  return (
    <ModaleDialogue titre={t("production.ajout.titre", { repas })} onFermer={onFermer}>
      {estPlein && <p>{t("production.ajout.plein", { maximum: LIGNES_MAXIMUM })}</p>}
      {mets.isPending && <p role="status">{t("commun.chargement")}</p>}
      {mets.isError && <AlerteErreur erreur={mets.error} />}
      {mets.data !== undefined && (
        <>
          {mets.data.elements.length === 0 ? <p>{t("production.ajout.aucun")}</p> : (
            <ul className="liste-actions">
              {mets.data.elements.map((element) => (
                <li key={element.id}>
                  <button type="button" disabled={estPlein || dejaChoisis.includes(element.id)} onClick={() => onAjouter(element)}>
                    {t("production.ajout.ajouter", { mets: element.nom })}
                  </button>
                </li>
              ))}
            </ul>
          )}
          <Pagination page={mets.data.page} totalPages={mets.data.totalPages} onChanger={setPage} />
        </>
      )}
    </ModaleDialogue>
  );
}
