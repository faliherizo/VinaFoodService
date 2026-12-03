import { useTranslation } from "react-i18next";
import type { ConflitVersion } from "../../domaine/erreur/ErreursApi";

interface Proprietes {
  readonly conflit: ConflitVersion;
  readonly enRechargement: boolean;
  readonly onRecharger: () => void;
}

/** Instant lisible dans la langue de l'interface ; `null` si le serveur a transmis un instant illisible. */
function instantLisible(modifieLe: string, langue: string): string | null {
  const date = new Date(modifieLe);
  return Number.isNaN(date.getTime()) ? null
    : new Intl.DateTimeFormat(langue, { dateStyle: "long", timeStyle: "short" }).format(date);
}

/**
 * Édition concurrente (EF-03, ADR 0040), annoncée aux technologies d'assistance : nomme l'auteur et l'heure de la version
 * courante, rappelle que la saisie est conservée et propose de recharger la version courante sans l'effacer.
 */
export function AlerteConflitVersion({ conflit, enRechargement, onRecharger }: Proprietes) {
  const { t, i18n } = useTranslation();
  const instant = instantLisible(conflit.modifieLe, i18n.language);
  return (
    <div role="alert" className="alerte-erreur">
      <p>
        <strong>{t("commun.conflit.titre")}</strong>
      </p>
      <p>{instant === null ? t("commun.conflit.messageSansInstant", { auteur: conflit.auteur })
        : t("commun.conflit.message", { auteur: conflit.auteur, instant })}</p>
      <p>{t("commun.conflit.saisieConservee")}</p>
      <button type="button" onClick={onRecharger} disabled={enRechargement}>{t("commun.conflit.recharger")}</button>
    </div>
  );
}
