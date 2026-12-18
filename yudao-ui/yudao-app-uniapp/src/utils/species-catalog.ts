export type CatalogKind = "animal" | "plant";
export const catalogLevels = [
  ["phylumName", "门"],
  ["className", "纲"],
  ["orderName", "目"],
  ["familyName", "科"],
  ["genusName", "属"],
] as const;
export interface CatalogFacet {
  genusId?: number;
  phylumName?: string;
  className?: string;
  orderName?: string;
  familyName?: string;
  genusName?: string;
  count: number;
  classificationIncomplete?: boolean;
}
export type CatalogFilters = Record<string, string | number | boolean>;
export interface CatalogNode {
  key: string;
  name: string;
  rank: string;
  count: number;
  path: string[];
  filters: CatalogFilters;
  children: CatalogNode[];
}
export const incompleteTaxonomy = (row: CatalogFacet) =>
  row.classificationIncomplete === true ||
  catalogLevels.some(([key]) => !String(row[key] || "").trim());

/** Facets arrive in the same server order as paged rows. Keep that order throughout navigation. */
export function catalogTree(facets: CatalogFacet[]): CatalogNode[] {
  const roots: CatalogNode[] = [];
  let pending = 0;
  for (const facet of facets) {
    if (incompleteTaxonomy(facet)) {
      pending += Number(facet.count);
      continue;
    }
    let children = roots;
    const filters: CatalogFilters = {};
    const path: string[] = [];
    for (const [field, rank] of catalogLevels) {
      const name = String(facet[field]).trim();
      filters[field] = name;
      path.push(name);
      if (field === "genusName" && facet.genusId != null)
        filters.genusId = facet.genusId;
      const key = JSON.stringify(filters);
      let node = children.find((item) => item.key === key);
      if (!node) {
        node = {
          key,
          name,
          rank,
          count: 0,
          path: [...path],
          filters: { ...filters, unclassified: false },
          children: [],
        };
        children.push(node);
      }
      node.count += Number(facet.count);
      children = node.children;
    }
  }
  if (pending)
    roots.push({
      key: "unclassified",
      name: "分类待完善",
      rank: "待完善",
      count: pending,
      path: ["分类待完善"],
      filters: { unclassified: true },
      children: [],
    });
  return roots;
}

export function flattenCatalog(
  nodes: CatalogNode[],
  expanded?: Set<string>,
  keyword = "",
  depth = 0,
): Array<CatalogNode & { depth: number }> {
  const query = keyword.trim().toLowerCase();
  const matches = (node: CatalogNode): boolean =>
    node.path.join(" ").toLowerCase().includes(query) ||
    node.children.some(matches);
  return nodes.flatMap((node) => {
    if (query && !matches(node)) return [];
    const children =
      !expanded || query || expanded.has(node.key)
        ? flattenCatalog(node.children, expanded, keyword, depth + 1)
        : [];
    return [{ ...node, depth }, ...children];
  });
}

export function facetMatches(
  facet: CatalogFacet,
  filters: CatalogFilters = {},
): boolean {
  return Object.entries(filters).every(([key, value]) =>
    key === "unclassified"
      ? incompleteTaxonomy(facet) === value
      : String((facet as any)[key] ?? "") === String(value),
  );
}

export function familyKey(row: CatalogFacet): string {
  return incompleteTaxonomy(row)
    ? "unclassified"
    : JSON.stringify([
        row.phylumName,
        row.className,
        row.orderName,
        row.familyName,
      ]);
}

/** Only adjacent records are combined, so pagination never reorders or hides a returned row. */
export function catalogSections(
  rows: any[],
  facets: CatalogFacet[],
  filters: CatalogFilters = {},
) {
  const sections: Array<{
    key: string;
    name: string;
    path: string;
    count: number;
    rows: any[];
  }> = [];
  for (const row of rows) {
    const key = familyKey(row);
    let section = sections[sections.length - 1];
    if (!section || section.key !== key) {
      section = {
        key,
        name: key === "unclassified" ? "分类待完善" : row.familyName,
        path:
          key === "unclassified"
            ? "已有信息保留，完整分类可在管理端补充"
            : [row.className, row.orderName].filter(Boolean).join(" · "),
        count: facets
          .filter((f) => familyKey(f) === key && facetMatches(f, filters))
          .reduce((n, f) => n + Number(f.count), 0),
        rows: [],
      };
      sections.push(section);
    }
    section.rows.push(row);
  }
  return sections;
}
