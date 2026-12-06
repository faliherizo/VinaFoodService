import { useTranslation } from "react-i18next";
import type { FacteurPopularite, PartPopularite, PopulariteSite } from "../../domaine/modele/Popularite";
import type { TypePrevision } from "../../domaine/modele/Prevision";
import { formaterPourcentage, texteFacteur } from "../../domaine/regle/popularite";
import { libelleType } from "../../domaine/regle/prevision";

type Traduction = ReturnType<typeof useTranslation>["t"];

interface ProprietesFacteurs {
  readonly facteurs: readonly FacteurPopularite[];
  readonly types: readonly TypePrevision[];
  readonly t: Traduction;
  readonly langue: string;
}

/** Facteurs écrits (ADR 0104) : chaque critère retenu, relâché faute d'observations, ou sans valeur, dit en toutes lettres. */
export function ListeFacteursPopularite({ facteurs, types, t, langue }: ProprietesFacteurs) {
  return (
    <ul className="liste-facteurs">
      {facteurs.map((facteur) => {
        const texte = texteFacteur(facteur, types, langue);
        return <li key={facteur.source}>{t(texte.cle, texte.valeurs)}</li>;
      })}
    </ul>
  );
}

interface ProprietesBarres {
  readonly parts: readonly PartPopularite[];
  readonly types: readonly TypePrevision[];
  readonly t: Traduction;
  readonly langue: string;
}

/** Barres horizontales doublées du pourcentage et de l'intervalle en texte (1.4.1) ; la barre n'est qu'une redite visuelle. */
function BarresPopularite({ parts, types, t, langue }: ProprietesBarres) {
  return (
    <figure className="graphique-rapport">
      <figcaption>{t("recommandations.carte.legende")}</figcaption>
      <ol>
        {parts.map((part) => (
          <li key={part.typePlatId}>
            <span className="libelle-barre">{libelleType(types, part.typePlatId, langue)}</span>
            <svg className="piste-barre" aria-hidden="true" focusable="false" viewBox="0 0 100 10" preserveAspectRatio="none">
              <rect x="0" y="0" width={Math.max(0, Math.min(100, part.pourcentage))} height="10" />
            </svg>
            <span className="valeur-barre">{t("recommandations.carte.valeur", { pourcentage: formaterPourcentage(part.pourcentage, langue),
              minimum: formaterPourcentage(part.minimum, langue), maximum: formaterPourcentage(part.maximum, langue) })}</span>
          </li>
        ))}
      </ol>
    </figure>
  );
}

interface Proprietes {
  readonly reponse: PopulariteSite;
  readonly titreRepas: string;
}

/**
 * Carte « Popularité relative — repas » (EF-23, maquette 10) : part prévue de chaque type de plat offert ensemble, son intervalle,
 * la stratégie et ses facteurs ; une popularité non estimée ou un repas jamais observé le disent.
 */
export function CartePopularite({ reponse, titreRepas }: Proprietes) {
  const { t, i18n } = useTranslation();
  const popularite = reponse.popularite;
  return (
    <section aria-labelledby="titre-popularite" className="carte-a-utiliser">
      <h2 id="titre-popularite">{t("recommandations.carte.titre", { repas: titreRepas })}</h2>
      {!reponse.typesPlatDesignes && <p>{t("recommandations.carte.typesNonDesignes")}</p>}
      {popularite === null ? <p>{t("recommandations.carte.aucuneConfiguration")}</p> : (
        <>
          <p>{t("recommandations.carte.sousTitre", { strategie: t(`popularite.strategie.${popularite.strategie}`,
            { defaultValue: popularite.strategie }), count: popularite.observations, version: reponse.version })}</p>
          {popularite.repli && popularite.estimee && <p>{t("popularite.repli")}</p>}
          {popularite.estimee ? <BarresPopularite parts={popularite.parts} types={reponse.typesPlat} t={t} langue={i18n.language} />
            : <p>{t("popularite.nonEstimee")}</p>}
          <h3>{t("recommandations.carte.facteurs")}</h3>
          <ListeFacteursPopularite facteurs={popularite.facteurs} types={reponse.typesPlat} t={t} langue={i18n.language} />
        </>
      )}
    </section>
  );
}
