import { useTranslation } from "react-i18next";
import type { Attribution, InstallationPortee } from "../../domaine/modele/Acces";

interface Proprietes {
  readonly attributions: readonly Attribution[];
  readonly installations: readonly InstallationPortee[];
  readonly onRetirer: (attribution: string) => void;
}

/** Rôles attribués avec leur portée (toute l'organisation, ou le code de l'installation) et leur révocation. */
export function ListeAttributions({ attributions, installations, onRetirer }: Proprietes) {
  const { t } = useTranslation();
  if (attributions.length === 0) return <p>{t("identite.attributions.aucune")}</p>;
  const portee = (installationId: string | null) => installationId === null ? t("identite.attributions.toutLeTenant")
    : installations.find((installation) => installation.id === installationId)?.code ?? installationId;
  return (
    <ul aria-label={t("identite.attributions.liste")}>
      {attributions.map((existante) => (
        <li key={existante.id}>
          {`${existante.codeRole} — ${portee(existante.installationId)} `}
          <button type="button" onClick={() => onRetirer(existante.id)}>
            {t("identite.attributions.retirer", { role: existante.codeRole })}
          </button>
        </li>
      ))}
    </ul>
  );
}
