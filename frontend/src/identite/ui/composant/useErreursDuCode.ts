import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";

/** Refus du code lui-même (401 à la connexion, 422 à l'enrôlement) : dit sous le champ, comme une erreur de forme (400). */
const CODE_INVALIDE = "identite.second-facteur.code-invalide";

interface ErreursDuCode {
  /** Messages traduits à dire sous le champ du code. */
  readonly messages: readonly string[];
  /** Erreur qui ne tient pas au code saisi (débit, panne, défi expiré…) : annoncée par l'alerte commune. */
  readonly estAutre: boolean;
}

/** Sépare ce qui tient au code saisi (lié au champ, WCAG 3.3.1) de tout autre refus. */
export function useErreursDuCode(erreur: unknown): ErreursDuCode {
  const { t } = useTranslation();
  if (!(erreur instanceof ErreurApi)) return { messages: [], estAutre: erreur !== null && erreur !== undefined };
  const codes = [...erreur.erreursDuChamp("code"), ...(erreur.code === CODE_INVALIDE ? [CODE_INVALIDE] : [])];
  return {
    messages: codes.map((code) => t(`commun.erreur.${code}`, { defaultValue: t("commun.erreur.commun.validation.invalide") })),
    estAutre: codes.length === 0,
  };
}
