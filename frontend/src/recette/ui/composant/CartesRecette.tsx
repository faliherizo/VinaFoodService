import { useTranslation } from "react-i18next";
import { formaterListe } from "../../../commun/domaine/regle/formatsLocaux";
import type { AllergeneCalcule, References, VersionRecette } from "../../domaine/modele/Recette";
import { formaterDecimal } from "../../domaine/regle/formatage";
import { libelleReference } from "../../domaine/regle/references";
import { useQuantiteLisible } from "./useQuantiteLisible";

interface Proprietes {
  readonly version: VersionRecette;
  readonly references: References;
}

/** « Contient : Lait (Lait 2 %) » : la présence et les denrées sources sont écrites, jamais portées par la couleur (CA-13, CA-18). */
function useTexteAllergene(references: References): (allergene: AllergeneCalcule) => string {
  const { t, i18n } = useTranslation();
  return (allergene) => {
    const libelle = libelleReference(references.allergenes, allergene.allergeneId, i18n.language);
    const avecSources = allergene.denrees.length === 0 ? libelle
      : t("recette.allergenesCalcules.sources", { allergene: libelle, denrees: formaterListe(allergene.denrees, i18n.language) });
    return t(allergene.presence === "CONTIENT" ? "recette.allergenesCalcules.contient" : "recette.allergenesCalcules.traces",
      { allergene: avecSources });
  };
}

/** Allergènes calculés à partir des ingrédients, non modifiables (CA-13). */
export function CarteAllergenes({ version, references }: Proprietes) {
  const { t } = useTranslation();
  const texte = useTexteAllergene(references);
  return (
    <section aria-labelledby="titre-allergenes" className="carte-allergenes">
      <h2 id="titre-allergenes">{t("recette.allergenesCalcules.titre")}</h2>
      <p className="detail-ligne">{t("recette.allergenesCalcules.explication")}</p>
      {version.allergenes.length === 0 ? <p>{t("recette.allergenesCalcules.aucun")}</p> : (
        <ul className="liste-recette">{version.allergenes.map((allergene) => <li key={allergene.allergeneId}>{texte(allergene)}</li>)}</ul>
      )}
    </section>
  );
}

/** Portion servie et ustensiles qui la mesurent (EF-06) : « 1 × Louche n° 6 ». */
export function CarteService({ version, references }: Proprietes) {
  const { t, i18n } = useTranslation();
  const quantite = useQuantiteLisible(references.unites);
  return (
    <section aria-labelledby="titre-service">
      <h2 id="titre-service">{t("recette.service.titre")}</h2>
      <dl className="fiche-generale">
        <dt>{t("recette.service.portion")}</dt>
        <dd>{version.portion === null ? t("recette.nonPrecise") : quantite(version.portion.valeur, version.portion.uniteId)}</dd>
        <dt>{t("recette.service.ustensiles")}</dt>
        <dd>
          {version.ustensiles.length === 0 ? t("recette.service.aucunUstensile") : (
            <ul className="liste-recette">
              {version.ustensiles.map((ustensile) => (
                <li key={ustensile.ustensileId}>{t("recette.service.ustensile", { nombre: ustensile.nombre,
                  ustensile: libelleReference(references.ustensiles, ustensile.ustensileId, i18n.language) })}</li>
              ))}
            </ul>
          )}
        </dd>
      </dl>
    </section>
  );
}

/** Rendement calculé par le serveur et les pertes qui le déterminent (CA-12, EF-04). */
export function CarteRendement({ version }: { readonly version: VersionRecette }) {
  const { t, i18n } = useTranslation();
  const pourcentage = (valeur: number) => t("recette.rendement.pourcentage", { valeur: formaterDecimal(valeur, i18n.language) });
  return (
    <section aria-labelledby="titre-rendement">
      <h2 id="titre-rendement">{t("recette.rendement.titre")}</h2>
      <dl className="fiche-generale">
        <dt>{t("recette.rendement.valeur")}</dt>
        <dd>{pourcentage(version.rendement)}</dd>
        <dt>{t("recette.rendement.pertePreparation")}</dt>
        <dd>{pourcentage(version.pertePreparation)}</dd>
        <dt>{t("recette.rendement.perteCuisson")}</dt>
        <dd>{pourcentage(version.perteCuisson)}</dd>
      </dl>
    </section>
  );
}
