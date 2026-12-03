import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { NavLink, useLocation } from "react-router";

/**
 * Lien de la barre latérale : chemin, clé du libellé, et soit une `permission` (absente : lien ouvert à toute session), soit
 * des `permissions` dont une seule suffit (écran partagé par deux rôles, ex. rédaction et approbation) — jamais les deux.
 */
export type LienNavigation = { readonly chemin: string; readonly libelle: string } & (
  { readonly permission?: string; readonly permissions?: never } |
  { readonly permissions: readonly [string, ...string[]]; readonly permission?: never });

/** Groupe de la barre latérale des maquettes : clé de traduction du groupe et ses liens. */
export interface GroupeNavigation {
  readonly cle: string;
  readonly liens: readonly LienNavigation[];
}

interface Proprietes {
  readonly id: string;
  readonly groupes: readonly GroupeNavigation[];
  readonly onNaviguer: () => void;
}

/** Sous-menu repliable (motif « disclosure ») : bouton au libellé du groupe, liste des liens affichée ou masquée. */
function Groupe({ groupe, onNaviguer }: { readonly groupe: GroupeNavigation; readonly onNaviguer: () => void }) {
  const { t } = useTranslation();
  const id = useId();
  const { pathname } = useLocation();
  const [estOuvert, setOuvert] = useState(true);
  const contientLaVue = groupe.liens.some((lien) => lien.chemin === pathname);
  return (
    <li className={contientLaVue ? "groupe-navigation groupe-courant" : "groupe-navigation"}>
      <button type="button" className="bascule-groupe" aria-expanded={estOuvert} aria-controls={id}
        onClick={() => { setOuvert(!estOuvert); }}>
        <span>{t(`application.groupe.${groupe.cle}`)}</span>
        <span className="chevron" aria-hidden="true" />
      </button>
      <ul id={id} hidden={!estOuvert}>
        {groupe.liens.map((lien) => (
          <li key={lien.chemin}><NavLink to={lien.chemin} end onClick={onNaviguer}>{t(`application.${lien.libelle}`)}</NavLink></li>
        ))}
      </ul>
    </li>
  );
}

/** Navigation principale groupée des maquettes ; chaque groupe se replie et se déplie indépendamment. */
export function NavigationPrincipale({ id, groupes, onNaviguer }: Proprietes) {
  const { t } = useTranslation();
  return (
    <nav id={id} aria-label={t("application.navigation")} className="navigation-laterale">
      <ul className="groupes-navigation">
        {groupes.map((groupe) => <Groupe key={groupe.cle} groupe={groupe} onNaviguer={onNaviguer} />)}
      </ul>
    </nav>
  );
}
