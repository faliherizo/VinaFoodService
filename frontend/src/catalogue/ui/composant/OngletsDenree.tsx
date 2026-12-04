import type { ReactNode } from "react";
import { useTranslation } from "react-i18next";
import type { Article, Denree, References } from "../../domaine/modele/Denree";
import { OngletArticles } from "./OngletArticles";
import { OngletConversions } from "./OngletConversions";
import { OngletGeneral } from "./OngletGeneral";
import { OngletNutrition } from "./OngletNutrition";
import { Onglets } from "./Onglets";

/** Commandes d'écriture offertes dans les onglets ; absentes sans permission ou sur une denrée retirée. */
export interface CommandesOnglets {
  readonly onNutrition: () => void;
  readonly onConversions: () => void;
  readonly onArticle: () => void;
  readonly onRetirerArticle: (article: Article) => void;
}

interface Proprietes {
  readonly denree: Denree;
  readonly references: References;
  readonly commandes: CommandesOnglets | null;
}

function Commande({ libelle, onClick }: { readonly libelle: string; readonly onClick: () => void }) {
  return <div className="actions"><button type="button" onClick={onClick}>{libelle}</button></div>;
}

/** Les quatre onglets de la fiche (maquette 04) ; chaque onglet porte sa commande d'écriture. */
export function OngletsDenree({ denree, references, commandes }: Proprietes) {
  const { t } = useTranslation();
  const avec = (contenu: ReactNode, commande: (offertes: CommandesOnglets) => ReactNode) => (commandes === null ? contenu
    : <>{commande(commandes)}{contenu}</>);
  return (
    <Onglets libelle={t("catalogue.fiche.onglets")} onglets={[
      { cle: "general", libelle: t("catalogue.fiche.general"), contenu: <OngletGeneral denree={denree} references={references} /> },
      { cle: "nutrition", libelle: t("catalogue.fiche.nutrition"), contenu: avec(
        <OngletNutrition valeurs={denree.valeursNutritives} references={references} />,
        (offertes) => <Commande libelle={t("catalogue.nutrition.bouton")} onClick={offertes.onNutrition} />) },
      { cle: "articles", libelle: t("catalogue.fiche.articles"), contenu: avec(
        <OngletArticles denree={denree} references={references} onRetirer={commandes === null ? null : commandes.onRetirerArticle} />,
        (offertes) => <Commande libelle={t("catalogue.article.bouton")} onClick={offertes.onArticle} />) },
      { cle: "conversions", libelle: t("catalogue.fiche.conversions"), contenu: avec(
        <OngletConversions denree={denree} references={references} />,
        (offertes) => <Commande libelle={t("catalogue.conversions.bouton")} onClick={offertes.onConversions} />) },
    ]} />
  );
}
