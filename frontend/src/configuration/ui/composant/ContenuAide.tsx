import { useTranslation } from "react-i18next";
import { Link } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useComplementAide } from "../../application/cas-utilisation/useAide";
import type { BlocAide } from "../../domaine/modele/Aide";
import { blocsAAfficher, estLienSur, textesDeListe } from "../../domaine/regle/aide";

/** Liste traduite (étapes, notions) de la ressource désignée. */
function useListe(): (cle: string) => readonly string[] {
  const { t } = useTranslation();
  return (cle) => textesDeListe(t(cle, { returnObjects: true }));
}

/** Lien d'une consigne : interne par le routeur, externe dans un onglet annoncé (G201) ; une adresse non sûre reste du texte (règle 4). */
function LienConsigne({ bloc }: { readonly bloc: Extract<BlocAide, { type: "LIEN" }> }) {
  const { t } = useTranslation();
  if (!estLienSur(bloc.adresse)) return <>{bloc.libelle}</>;
  if (bloc.adresse.startsWith("/")) return <Link to={bloc.adresse}>{bloc.libelle}</Link>;
  return <a href={bloc.adresse} rel="noopener noreferrer" target="_blank">{t("aide.ui.nouvelOnglet", { libelle: bloc.libelle })}</a>;
}

/** Consignes de l'organisation (MT-11, règle 4) : paragraphes et liens, dans la langue de l'interface ou, à défaut, en fr-CA. */
function ConsignesOrganisation({ cle }: { readonly cle: string }) {
  const { t, i18n } = useTranslation();
  const complement = useComplementAide(cle);
  if (complement.isError) return <AlerteErreur erreur={complement.error} />;
  if (complement.data === undefined || complement.data === null) return null;
  const affiches = blocsAAfficher(complement.data, i18n.language);
  return (
    <section aria-labelledby={`aide-consignes-${cle}`} lang={affiches.langue}>
      <h3 id={`aide-consignes-${cle}`} lang={i18n.language}>{t("aide.ui.consignes")}</h3>
      {affiches.blocs.map((bloc, rang) => (bloc.type === "PARAGRAPHE"
        ? <p key={String(rang)}>{bloc.texte}</p>
        : <p key={String(rang)}><LienConsigne bloc={bloc} /></p>))}
    </section>
  );
}

/**
 * Aide d'un écran (MT-11, règle 2) : objet, étapes principales, notions (contenu de l'éditeur, fr-CA et en-CA), puis consignes de
 * l'organisation si elle en a défini.
 */
export function ContenuAide({ cle }: { readonly cle: string }) {
  const { t } = useTranslation();
  const liste = useListe();
  return (
    <div className="contenu-aide">
      <h3>{t("aide.ui.objet")}</h3>
      <p>{t(`aide.${cle}.objet`)}</p>
      <h3>{t("aide.ui.etapes")}</h3>
      <ol>{liste(`aide.${cle}.etapes`).map((etape) => <li key={etape}>{etape}</li>)}</ol>
      <h3>{t("aide.ui.notions")}</h3>
      <ul>{liste(`aide.${cle}.notions`).map((notion) => <li key={notion}>{notion}</li>)}</ul>
      <ConsignesOrganisation cle={cle} />
    </div>
  );
}
