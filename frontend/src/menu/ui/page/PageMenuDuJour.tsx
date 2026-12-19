import { useId, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { Link, useSearchParams } from "react-router";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { useMenuDuJour } from "../../application/cas-utilisation/useMenuDuJour";
import type { MenuDuJour, MetsDuJour, RepasDuJour, SiteMenuDuJour } from "../../domaine/modele/MenuDuJour";
import { allergenesEcrits, dateLongue } from "../../domaine/regle/menuDuJour";
import { OngletsRepas } from "../composant/OngletsRepas";

/** Chemin de la nouvelle demande de traiteur de l'espace résident (VF-30). */
const CHEMIN_DEMANDE_TRAITEUR = "/resident/traiteur/nouvelle";

/** Site, jour et repas lus dans l'adresse ; vides : premier site consultable, aujourd'hui, premier repas. */
interface Adresse {
  readonly site: string;
  readonly jour: string;
  readonly repas: string;
}

function lireAdresse(parametres: URLSearchParams): Adresse {
  return { site: parametres.get("site") ?? "", jour: parametres.get("jour") ?? "", repas: parametres.get("repas") ?? "" };
}

function ChoixSite({ sites, site, onAfficher }: { readonly sites: readonly SiteMenuDuJour[]; readonly site: string;
  readonly onAfficher: (site: string) => void }) {
  const { t } = useTranslation();
  const afficher = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    onAfficher(valeurDuChamp(new FormData(evenement.currentTarget), "site"));
  };
  return (
    <form onSubmit={afficher} noValidate aria-label={t("menu.menuDuJour.choixSite")} className="filtres">
      <ChampSelection key={site} libelle={t("menu.menuDuJour.site")} nom="site" erreur={null} valeurInitiale={site}
        options={sites.map((candidat) => ({ valeur: candidat.id, libelle: candidat.nom }))} />
      <button type="submit">{t("menu.menuDuJour.afficher")}</button>
    </form>
  );
}

/** Commande de jour inactive par `aria-disabled` : atteindre le bord de la fenêtre ne lui retire pas le focus. */
function CommandeJour({ libelle, jour, onJour }: { readonly libelle: string; readonly jour: string | null;
  readonly onJour: (jour: string) => void }) {
  return (
    <button type="button" aria-disabled={jour === null} onClick={() => { if (jour !== null) onJour(jour); }}>{libelle}</button>
  );
}

function ChoixJour({ menu, onJour }: { readonly menu: MenuDuJour; readonly onJour: (jour: string) => void }) {
  const { t } = useTranslation();
  const ailleurs = menu.jour === menu.aujourdhui ? null : menu.aujourdhui;
  return (
    <nav aria-label={t("menu.menuDuJour.choixJour")} className="actions">
      <CommandeJour libelle={t("menu.menuDuJour.precedent")} jour={menu.precedent} onJour={onJour} />
      <CommandeJour libelle={t("menu.menuDuJour.aujourdhui")} jour={ailleurs} onJour={onJour} />
      <CommandeJour libelle={t("menu.menuDuJour.suivant")} jour={menu.suivant} onJour={onJour} />
    </nav>
  );
}

function CarteMets({ mets }: { readonly mets: MetsDuJour }) {
  const { t, i18n } = useTranslation();
  const contient = allergenesEcrits(mets, "CONTIENT", i18n.language);
  const traces = allergenesEcrits(mets, "TRACES", i18n.language);
  const titre = useId();
  return (
    <article className="carte-demande" aria-labelledby={titre}>
      <h3 id={titre}>{mets.nom}</h3>
      {mets.typePlat !== null && <p>{t("menu.menuDuJour.typePlat", { type: libelleTraduit(mets.typePlat.libelles, i18n.language, "") })}</p>}
      <p>{contient.length === 0 ? t("menu.menuDuJour.aucunAllergene") : t("menu.menuDuJour.allergenes", { liste: contient.join(", ") })}</p>
      {traces.length > 0 && <p>{t("menu.menuDuJour.traces", { liste: traces.join(", ") })}</p>}
    </article>
  );
}

function Repas({ repas, actif, onRepas }: { readonly repas: readonly RepasDuJour[]; readonly actif: string;
  readonly onRepas: (repas: string) => void }) {
  const { t, i18n } = useTranslation();
  const courant = repas.find((candidat) => candidat.typeRepasId === actif) ?? repas[0];
  if (courant === undefined) return <p>{t("menu.menuDuJour.aucunRepas")}</p>;
  const onglets = repas.map((candidat) => ({ cle: candidat.typeRepasId,
    libelle: libelleTraduit(candidat.libelles, i18n.language, candidat.typeRepasId) }));
  return (
    <OngletsRepas libelle={t("menu.menuDuJour.repas")} onglets={onglets} actif={courant.typeRepasId} onChoisir={onRepas}>
      <ul className="cartes-demandes">
        {courant.mets.map((mets) => <li key={mets.recetteId}><CarteMets mets={mets} /></li>)}
      </ul>
    </OngletsRepas>
  );
}

interface ProprietesMenu {
  readonly menu: MenuDuJour;
  readonly adresse: Adresse;
  readonly onAdresse: (suivante: Partial<Adresse>) => void;
}

function Menu({ menu, adresse, onAdresse }: ProprietesMenu) {
  const { t, i18n } = useTranslation();
  if (menu.site === null || menu.jour === null) return <p>{t("menu.menuDuJour.aucunSite")}</p>;
  const date = dateLongue(menu.jour, i18n.language);
  const site = menu.site;
  return (
    <>
      {menu.sites.length > 1
        ? <ChoixSite sites={menu.sites} site={site.id} onAfficher={(choisi) => { onAdresse({ site: choisi, jour: "", repas: "" }); }} />
        : <p>{t("menu.menuDuJour.siteUnique", { site: site.nom })}</p>}
      <h2>{menu.jour === menu.aujourdhui ? t("menu.menuDuJour.dateAujourdhui", { date }) : date}</h2>
      <p role="status" className="visuellement-masque">{t("menu.menuDuJour.annonce", { site: site.nom, date })}</p>
      <ChoixJour menu={menu} onJour={(jour) => { onAdresse({ site: site.id, jour }); }} />
      {menu.publie ? <Repas repas={menu.repas} actif={adresse.repas} onRepas={(repas) => { onAdresse({ repas }); }} />
        : <p>{t("menu.menuDuJour.nonPublie")}</p>}
    </>
  );
}

/**
 * « Menu du jour » de l'espace résident (VF-42, maquette 20, téléphone) : menu approuvé du site au jour demandé, onglets des types de
 * repas, une carte par plat avec ses allergènes écrits. Aucun coût ni aucune donnée personnelle.
 */
export function PageMenuDuJour({ peutDemanderTraiteur }: { readonly peutDemanderTraiteur: boolean }) {
  const { t } = useTranslation();
  const [parametres, setParametres] = useSearchParams();
  const adresse = lireAdresse(parametres);
  const menu = useMenuDuJour(adresse.site, adresse.jour);
  const naviguer = (suivante: Partial<Adresse>) => {
    const fusion = { ...adresse, ...suivante };
    setParametres(new URLSearchParams(Object.entries(fusion).filter(([, valeur]) => valeur !== "")));
  };
  return (
    <main className="espace-resident">
      <h1>{t("menu.menuDuJour.titre")}</h1>
      <p>{t("menu.menuDuJour.sousTitre")}</p>
      {menu.isPending && <p role="status">{t("commun.chargement")}</p>}
      {menu.isError && <AlerteErreur erreur={menu.error} />}
      {menu.isSuccess && <Menu menu={menu.data} adresse={adresse} onAdresse={naviguer} />}
      {peutDemanderTraiteur && (
        <p><Link to={CHEMIN_DEMANDE_TRAITEUR} className="lien-commande">{t("menu.menuDuJour.demanderTraiteur")}</Link></p>
      )}
    </main>
  );
}
