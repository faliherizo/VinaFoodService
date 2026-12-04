import { useTranslation } from "react-i18next";
import type { References, VersionRecette } from "../../domaine/modele/Recette";
import { formaterDecimal } from "../../domaine/regle/formatage";
import { libelleReference } from "../../domaine/regle/references";

interface Proprietes {
  readonly version: VersionRecette;
  readonly references: References;
}

/** Valeur facultative mise en forme, ou « Non précisé » : jamais une cellule vide. */
function useValeur(): (valeur: number | null, cle: "minutes" | "degres") => string {
  const { t, i18n } = useTranslation();
  return (valeur, cle) => (valeur === null ? t("recette.nonPrecise")
    : t(`recette.preparation.${cle}`, { valeur: formaterDecimal(valeur, i18n.language) }));
}

function Cuisson({ version, references }: Proprietes) {
  const { t, i18n } = useTranslation();
  const valeur = useValeur();
  return (
    <>
      <h3>{t("recette.preparation.cuisson")}</h3>
      <dl className="fiche-generale">
        <dt>{t("recette.preparation.mode")}</dt>
        <dd>{version.modeCuissonId === null ? t("recette.nonPrecise")
          : libelleReference(references.modesCuisson, version.modeCuissonId, i18n.language)}</dd>
        <dt>{t("recette.preparation.tempsPreparation")}</dt>
        <dd>{valeur(version.tempsPreparation, "minutes")}</dd>
        <dt>{t("recette.preparation.tempsCuisson")}</dt>
        <dd>{valeur(version.tempsCuisson, "minutes")}</dd>
        <dt>{t("recette.preparation.temperature")}</dt>
        <dd>{valeur(version.temperatureCuisson, "degres")}</dd>
      </dl>
    </>
  );
}

/** Maintien de la qualité (EF-03) : la consigne en gras, puis la température et la durée maximale. */
function Maintien({ version }: { readonly version: VersionRecette }) {
  const { t } = useTranslation();
  const valeur = useValeur();
  return (
    <>
      <h3>{t("recette.preparation.maintien")}</h3>
      <p>{version.consigneMaintien === null ? t("recette.preparation.aucuneConsigne") : <strong>{version.consigneMaintien}</strong>}</p>
      <dl className="fiche-generale">
        <dt>{t("recette.preparation.temperatureMaintien")}</dt>
        <dd>{valeur(version.temperatureMaintien, "degres")}</dd>
        <dt>{t("recette.preparation.dureeMaintien")}</dt>
        <dd>{valeur(version.dureeMaintien, "minutes")}</dd>
      </dl>
    </>
  );
}

/** Préparation (CA-12, EF-03) : étapes numérotées, cuisson, maintien de la qualité. */
export function Preparation({ version, references }: Proprietes) {
  const { t } = useTranslation();
  return (
    <section aria-labelledby="titre-preparation">
      <h2 id="titre-preparation">{t("recette.preparation.titre")}</h2>
      <h3>{t("recette.preparation.etapes")}</h3>
      {version.etapes.length === 0 ? <p>{t("recette.preparation.aucuneEtape")}</p> : (
        <ol className="etapes-recette">{version.etapes.map((etape, rang) => <li key={`${String(rang)}-${etape}`}>{etape}</li>)}</ol>
      )}
      <Cuisson version={version} references={references} />
      <Maintien version={version} />
    </section>
  );
}
