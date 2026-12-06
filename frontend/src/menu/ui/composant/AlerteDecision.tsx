import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";

/** Refus qui appellent un nouveau calcul : proposition périmée, ou cycle modifié depuis la lecture (ADR 0040). */
const A_RECALCULER: ReadonlySet<string> = new Set(["menu.recommandation.perimee", "commun.conflit.modification-concurrente"]);

interface Proprietes {
  readonly erreur: unknown;
  readonly onRecalculer: () => void;
}

/**
 * Échec d'une décision : une proposition périmée (le cycle a changé, ou elle a déjà été décidée) le dit et propose « Recalculer » ;
 * toute autre erreur est annoncée telle quelle.
 */
export function AlerteDecision({ erreur, onRecalculer }: Proprietes) {
  const { t } = useTranslation();
  if (!(erreur instanceof ErreurApi && erreur.statut === 409 && A_RECALCULER.has(erreur.code))) return <AlerteErreur erreur={erreur} />;
  return (
    <div role="alert" className="alerte-erreur">
      <p><strong>{t("menu.recommandation.perimee.titre")}</strong></p>
      <p>{t(`commun.erreur.${erreur.code}`)}</p>
      <button type="button" onClick={onRecalculer}>{t("menu.recommandation.perimee.recalculer")}</button>
    </div>
  );
}
