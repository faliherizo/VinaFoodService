import { useTranslation } from "react-i18next";
import type { Recette, References } from "../../domaine/modele/Recette";
import { libelleReference } from "../../domaine/regle/references";

interface Proprietes {
  readonly recette: Recette;
  readonly references: References;
  /** Version affichée. */
  readonly numero: number;
}

/** En-tête de la fiche (CA-17) : nom du mets, « Version n », état de la version en pastille écrite, type de plat. */
export function EnteteRecette({ recette, references, numero }: Proprietes) {
  const { t, i18n } = useTranslation();
  const etat = recette.versions.find((version) => version.numero === numero)?.etat;
  return (
    <>
      <h1>{recette.nom}</h1>
      <p className="sous-titre-recette">
        <span>{t("recette.fiche.version", { numero })}</span>
        {etat !== undefined && <span className="pastille">{t(`recette.etatVersion.${etat}`)}</span>}
        <span>{libelleReference(references.typesPlat, recette.typePlatId, i18n.language)}</span>
      </p>
    </>
  );
}
