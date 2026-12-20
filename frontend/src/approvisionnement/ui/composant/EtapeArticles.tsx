import { useTranslation } from "react-i18next";
import { formaterDateCivile, formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import type { ArticleReception, AvisReception, Constat, PropositionAvis } from "../../domaine/modele/Reception";
import { propositionAvis } from "../../domaine/regle/receptions";
import { useFormatMontant } from "./useFormatMontant";

interface Proprietes {
  readonly articles: readonly ArticleReception[];
  /** Avis du fournisseur : ce qu'il annonce pour l'article courant (VF-53) ; `null` sans avis. */
  readonly avis: AvisReception | null;
  readonly rang: number;
  readonly onChoisir: (rang: number) => void;
  /** Absent : réception figée, pas encore commencée ou permission manquante. */
  readonly onConstater: ((article: ArticleReception) => void) | undefined;
}

/** Dernier constat d'un article : quantités, écart au bon, substitution et péremption. */
function ResumeConstat({ constat }: { readonly constat: Constat }) {
  const { t, i18n } = useTranslation();
  const nombre = (valeur: number) => formaterNombre(valeur, i18n.language);
  const substitution = constat.substitution;
  return (
    <ul className="resume-constat">
      <li>{t("approvisionnement.reception.article.constate", { livree: nombre(constat.quantiteLivree),
        gardee: nombre(constat.quantiteAcceptee), retournee: nombre(constat.quantiteRetournee) })}</li>
      <li><span className="pastille">{t(`approvisionnement.reception.article.ecart.${constat.ecart}`)}</span></li>
      {substitution !== null && <li>{t("approvisionnement.reception.article.substitution", { description: substitution.description,
        decision: t(`approvisionnement.reception.article.${substitution.estAcceptee ? "acceptee" : "refusee"}`) })}</li>}
      {constat.peremptionLe !== null && <li>{t("approvisionnement.reception.article.peremption",
        { jour: formaterDateCivile(constat.peremptionLe, i18n.language) })}</li>}
      {constat.numeroLot !== null && <li>{t("approvisionnement.reception.article.lot", { lot: constat.numeroLot })}</li>}
    </ul>
  );
}

/** Ce que l'avis du fournisseur annonce pour l'article : quantité, lot, péremption, substitution et type d'écart. */
function AnnonceAvis({ proposition, format }: { readonly proposition: PropositionAvis; readonly format: string }) {
  const { t, i18n } = useTranslation();
  return (
    <ul className="resume-constat" aria-label={t("approvisionnement.reception.avis.titre")}>
      <li>{t("approvisionnement.reception.avis.annonce", { quantite: formaterNombre(proposition.quantiteLivree, i18n.language), format })}
        {" "}<span className="pastille">{t(`approvisionnement.reception.avis.type.${proposition.type}`)}</span></li>
      {proposition.lot !== null && <li>{t("approvisionnement.reception.avis.lot", { lot: proposition.lot })}</li>}
      {proposition.peremptionLe !== null && <li>{t("approvisionnement.reception.avis.peremption",
        { jour: formaterDateCivile(proposition.peremptionLe, i18n.language) })}</li>}
      {proposition.codeSubstitut !== null && <li>{t("approvisionnement.reception.avis.substitut", { code: proposition.codeSubstitut })}</li>}
    </ul>
  );
}

/** Liste des articles : chacun se choisit et dit s'il est constaté (1 280 px : à gauche de l'article courant). */
function ListeArticles({ articles, rang, onChoisir }: Omit<Proprietes, "onConstater" | "avis">) {
  const { t } = useTranslation();
  return (
    <ul className="liste-articles" aria-label={t("approvisionnement.reception.article.liste")}>
      {articles.map((article, position) => (
        <li key={article.denreeId}>
          <button type="button" aria-current={position === rang ? "true" : undefined} onClick={() => onChoisir(position)}>
            {article.denree}
            <small>{article.constat === null ? t("approvisionnement.reception.article.aConstater")
              : t(`approvisionnement.reception.article.ecart.${article.constat.ecart}`)}</small>
          </button>
        </li>))}
    </ul>
  );
}

/** Étape 2 : « Article n sur N », carte de l'article courant (commandé, prix convenu, constat), navigation entre articles. */
export function EtapeArticles({ articles, avis, rang, onChoisir, onConstater }: Proprietes) {
  const { t, i18n } = useTranslation();
  const montant = useFormatMontant();
  const article = articles[rang];
  if (article === undefined) return null;
  const proposition = propositionAvis(avis, article);
  return (
    <div className="disposition-reception">
      <ListeArticles articles={articles} rang={rang} onChoisir={onChoisir} />
      <section className="carte-article" aria-labelledby="article-courant">
        <p>{t("approvisionnement.reception.article.position", { rang: rang + 1, total: articles.length })}</p>
        <h2 id="article-courant">{article.denree}</h2>
        <p>{t("approvisionnement.reception.article.commande", { quantite: formaterNombre(article.commandee, i18n.language),
          format: article.format, prix: montant(article.prix) })}</p>
        {article.constat === null ? <p>{t("approvisionnement.reception.article.aConstater")}</p>
          : <ResumeConstat constat={article.constat} />}
        {proposition !== null && <AnnonceAvis proposition={proposition} format={article.format} />}
        <div className="actions">
          <button type="button" disabled={rang === 0} onClick={() => onChoisir(rang - 1)}>
            {t("approvisionnement.reception.article.precedent")}</button>
          {onConstater !== undefined && <button type="button" onClick={() => onConstater(article)}>
            {t("approvisionnement.reception.article.constater", { denree: article.denree })}</button>}
          <button type="button" className="principal" disabled={rang === articles.length - 1} onClick={() => onChoisir(rang + 1)}>
            {t("approvisionnement.reception.article.suivant")}</button>
        </div>
      </section>
    </div>
  );
}
