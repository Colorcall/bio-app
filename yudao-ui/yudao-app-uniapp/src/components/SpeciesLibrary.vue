<template>
  <view class="species-lib">
    <view class="lib-header">
      <view class="catalog-nav">
        <view class="seg">
          <button
            v-for="tab in tabs"
            :key="tab.key"
            :class="{ active: type === tab.key }"
            @click="switchType(tab.key)"
          >
            {{ tab.label }}
          </button>
        </view>
        <button v-if="type !== 'classification'" class="catalog-add" @click="openNew">
          <text>＋</text> 新增{{ kind === "animal" ? "动物" : "植物" }}
        </button>
      </view>
      <view class="search">
        <uni-icons type="search" size="18" color="#7c9273" />
        <input
          v-model="searchText"
          :placeholder="
            type === 'classification'
              ? '搜索分类名称'
              : '搜索中文名、拉丁名或别名'
          "
          confirm-type="search"
          @confirm="onSearch"
        />
        <button v-if="searchText" aria-label="清除搜索" @click="clearSearch">
          ×
        </button>
        <button class="search-submit" @click="onSearch">搜索</button>
      </view>
      <template v-if="type !== 'classification'">
        <scroll-view scroll-x class="quick-scroll">
          <view class="quick-list">
            <button :class="{ chosen: !selected }" @click="chooseNode(null)">
              全部
              <text>{{ facetTotal }}</text>
            </button>
            <button
              v-for="node in quickNodes"
              :key="node.key"
              :class="{ chosen: selected?.key === node.key }"
              @click="chooseNode(node)"
            >
              {{ quickLabel(node) }}
              <text>{{ node.count }}</text>
            </button>
          </view>
        </scroll-view>
        <view class="filter-bar">
          <view class="current-path">
            <text>当前分类</text>
            <text>{{ selected ? selected.path.join(" › ") : "全部分类" }}</text>
          </view>
          <button class="filter-button" @click="drawer = true">
            ☷ 筛选分类
          </button>
        </view>
        <view class="result-bar">
          <text>
            共
            <text class="result-number">{{ total }}</text>
            种 · 已加载 {{ list.length }} 种
          </text>
          <button v-if="selected" @click="chooseNode(null)">清除筛选</button>
          <button class="to-submissions" @click="openSubmissions">我的提交 ›</button>
        </view>
      </template>
      <view v-else class="tree-kind-tabs">
        <button
          :class="{ chosen: kind === 'animal' }"
          @click="changeKind('animal')"
        >
          动物分类
        </button>
        <button
          :class="{ chosen: kind === 'plant' }"
          @click="changeKind('plant')"
        >
          植物分类
        </button>
        <text>点击分类查看物种</text>
      </view>
    </view>
    <view v-if="error" class="error-banner">
      <text>{{ error }}</text>
      <button @click="retryLoad">重试</button>
    </view>
    <scroll-view
      scroll-y
      class="lib-scroll"
      :scroll-top="scrollTop"
      @scrolltolower="loadMore"
    >
      <view v-if="loading" class="lib-tip">正在整理名录…</view>
      <template v-else-if="type === 'classification'">
        <view class="directory-intro">
          <text>分类目录</text>
          <text>{{ facetTotal }} 种 · 完整名录统计</text>
        </view>
        <view v-if="!visibleTree.length" class="lib-tip">暂无匹配的分类</view>
        <view
          v-for="node in visibleTree"
          :key="node.key"
          class="taxonomy-row"
          :style="{ paddingLeft: 12 + node.depth * 14 + 'px' }"
        >
          <button
            class="tree-toggle"
            :aria-label="'展开' + node.name"
            @click="toggleNode(node)"
          >
            {{
              node.children.length
                ? expanded.has(node.key) || taxonomySearch
                  ? "−"
                  : "+"
                : "·"
            }}
          </button>
          <view class="taxonomy-info" @click="openCategory(node)">
            <view>
              <text class="rank-label">{{ node.rank }}</text>
              <text>{{ node.name }}</text>
            </view>
            <text class="taxon-path">{{ node.path.join(" › ") }}</text>
          </view>
          <button class="taxon-count" @click="openCategory(node)">
            {{ node.count }} 种 ›
          </button>
        </view>
      </template>
      <template v-else>
        <view v-if="!sections.length" class="lib-tip">
          <text>{{ error ? "数据暂未加载成功" : "没有匹配的物种" }}</text>
          <text class="muted">可清除筛选，或尝试其他名称</text>
        </view>
        <view
          v-for="section in sections"
          :key="section.key"
          class="family-section"
          :data-family-key="section.key"
        >
          <view class="family-heading" @click="toggleSection(section.key)">
            <view class="heading-main">
              <view>
                <text class="section-mark">
                  {{ section.key === "unclassified" ? "待完善" : "科" }}
                </text>
                <text class="family-name">{{ section.name }}</text>
              </view>
              <text class="family-path">{{ section.path }}</text>
            </view>
            <view class="family-count">
              <text>
                {{
                  facetsReady
                    ? section.count + " 种"
                    : "已加载 " + section.rows.length + " 种"
                }}
              </text>
              <text>{{ collapsed.has(section.key) ? "+" : "−" }}</text>
            </view>
          </view>
          <template v-if="!collapsed.has(section.key)">
            <template v-for="(item, index) in section.rows" :key="item.id">
              <view
                v-if="
                  section.key !== 'unclassified' &&
                  (index === 0 ||
                    item.genusId !== section.rows[index - 1].genusId)
                "
                class="genus-heading"
              >
                {{ item.genusName }}
                <text>属</text>
              </view>
              <view
                class="species-row"
                :data-species-id="item.id"
                @click="openDetail(item)"
              >
                <view class="sp-thumb">
                  <image
                    v-if="item.image && !failedImages[item.image]"
                    :src="item.image"
                    mode="aspectFit"
                    @error="failedImages[item.image] = true"
                  />
                  <view v-else class="thumb-empty">
                    <text>{{ kind === "animal" ? "◇" : "♧" }}</text>
                    <text>暂无图片</text>
                  </view>
                </view>
                <view class="sp-info">
                  <text class="sp-name">
                    {{ item.chineseName || "未命名物种" }}
                  </text>
                  <text class="sp-latin">
                    {{ item.speciesNameLatin || "拉丁名待完善" }}
                  </text>
                  <text class="sp-taxonomy">
                    {{
                      [item.familyName, item.genusName]
                        .filter(Boolean)
                        .join(" · ") || "分类信息待完善"
                    }}
                  </text>
                  <text v-if="item.protection" class="sp-protect">
                    {{ item.protection }}
                  </text>
                </view>
                <text class="detail-arrow">›</text>
              </view>
            </template>
          </template>
        </view>
        <view v-if="list.length" class="lib-more">
          <text v-if="finished">已显示全部 {{ total }} 种</text>
          <button v-else :disabled="loadingMore" @click="loadMore">
            {{ loadingMore ? "正在加载…" : "加载更多物种" }}
          </button>
        </view>
      </template>
      <view class="lib-bottom-pad" />
    </scroll-view>
    <view v-if="drawer" class="drawer-mask" @click.self="drawer = false">
      <view class="filter-drawer" role="dialog" aria-label="分类筛选">
        <view class="drawer-header">
          <view>
            <text>按分类查找</text>
            <text>
              {{ kind === "animal" ? "动物" : "植物" }} · {{ facetTotal }} 种
            </text>
          </view>
          <button aria-label="关闭分类筛选" @click="drawer = false">×</button>
        </view>
        <view class="drawer-search">
          <input
            v-model="taxonomySearch"
            placeholder="搜索门、纲、目、科、属"
          />
          <button v-if="taxonomySearch" @click="taxonomySearch = ''">
            清除
          </button>
        </view>
        <button class="all-classifications" @click="chooseNode(null)">
          查看全部分类
          <text>{{ facetTotal }} 种</text>
        </button>
        <scroll-view scroll-y class="drawer-scroll">
          <view v-if="!visibleTree.length" class="lib-tip">暂无匹配的分类</view>
          <view
            v-for="node in visibleTree"
            :key="node.key"
            class="taxonomy-row"
            :class="{ selected: selected?.key === node.key }"
            :style="{ paddingLeft: 8 + node.depth * 12 + 'px' }"
          >
            <button
              class="tree-toggle"
              :aria-label="'展开' + node.name"
              @click="toggleNode(node)"
            >
              {{
                node.children.length
                  ? expanded.has(node.key) || taxonomySearch
                    ? "−"
                    : "+"
                  : "·"
              }}
            </button>
            <view class="taxonomy-info" @click="chooseNode(node)">
              <view>
                <text class="rank-label">{{ node.rank }}</text>
                <text>{{ node.name }}</text>
              </view>
              <text class="taxon-path">{{ node.path.join(" › ") }}</text>
            </view>
            <button class="taxon-count" @click="chooseNode(node)">
              {{ node.count }} 种 ›
            </button>
          </view>
        </scroll-view>
      </view>
    </view>
    <SpeciesDetailSheet
      v-if="detail"
      :key="detail.kind + ':' + detail.id"
      :kind="detail.kind"
      :id="detail.id"
      :initial-name="detail.name"
      @close="detail = null"
    />
  </view>
</template>

<script lang="ts">
import { computed, defineComponent, ref } from "vue";
import { speciesRoute } from "@/utils/species-proposal";
import { speciesApi } from "@/api/bio/species";
import SpeciesDetailSheet from "@/components/SpeciesDetailSheet.vue";
import { levelLabel, speciesPhotos } from "@/utils/species-detail";
import {
  catalogTree,
  flattenCatalog,
  catalogSections,
  type CatalogKind,
  type CatalogNode,
  type CatalogFacet,
} from "@/utils/species-catalog";
export default defineComponent({
  name: "SpeciesLibrary",
  components: { SpeciesDetailSheet },
  setup() {
    type Tab = CatalogKind | "classification";
    const tabs: Array<{ key: Tab; label: string }> = [
      { key: "animal", label: "动物" },
      { key: "plant", label: "植物" },
      { key: "classification", label: "分类" },
    ];
    const type = ref<Tab>("animal"),
      kind = ref<CatalogKind>("animal"),
      keyword = ref(""),
      appliedKeyword = ref(""),
      taxonomySearch = ref("");
    const searchText = computed({
      get: () =>
        type.value === "classification" ? taxonomySearch.value : keyword.value,
      set: (value) => {
        if (type.value === "classification") taxonomySearch.value = value;
        else keyword.value = value;
      },
    });
    const list = ref<any[]>([]),
      facets = ref<CatalogFacet[]>([]),
      facetsReady = ref(false),
      total = ref(0),
      pageNo = ref(1);
    const loading = ref(false),
      loadingMore = ref(false),
      error = ref(""),
      finished = ref(false),
      drawer = ref(false),
      selected = ref<CatalogNode | null>(null);
    const expanded = ref(new Set<string>()),
      collapsed = ref(new Set<string>()),
      detail = ref<{ kind: CatalogKind; id: number; name: string } | null>(
        null,
      );
    const failedImages = ref<Record<string, boolean>>({}),
      scrollTop = ref(0),
      pageSize = 20;
    let revision = 0;
    const tree = computed(() => catalogTree(facets.value));
    const facetTotal = computed(() =>
      facetsReady.value
        ? facets.value.reduce((n, f) => n + Number(f.count), 0)
        : "—",
    );
    const quickNodes = computed(() =>
      flattenCatalog(tree.value).filter(
        (n) => n.rank === "纲" || n.key === "unclassified",
      ),
    );
    const visibleTree = computed(() =>
      flattenCatalog(tree.value, expanded.value, taxonomySearch.value),
    );
    const sections = computed(() =>
      catalogSections(list.value, facets.value, selected.value?.filters),
    );
    const params = (filters = true) => ({
      displayed: true,
      ...(appliedKeyword.value ? { keyword: appliedKeyword.value } : {}),
      ...(filters ? selected.value?.filters : {}),
    });
    const normalize = (raw: any, current: CatalogKind) => ({
      ...raw,
      id: current === "animal" ? raw.animalId : raw.plantId,
      image: speciesPhotos(current, raw)[0]?.url || "",
      protection: levelLabel(raw.protectionLevel, current),
    });
    const loadPage = async (reset = false, refreshFacets = false) => {
      if (
        !reset &&
        (loading.value ||
          loadingMore.value ||
          finished.value ||
          type.value === "classification")
      )
        return;
      const run = reset ? ++revision : revision,
        current = kind.value,
        nextPage = reset ? 1 : pageNo.value + 1;
      const query = { ...params(), pageNo: nextPage, pageSize },
        facetQuery = params(false);
      if (reset) {
        loading.value = true;
        loadingMore.value = false;
        error.value = "";
        list.value = [];
        total.value = 0;
        finished.value = false;
        scrollTop.value = 1;
        setTimeout(() => {
          scrollTop.value = 0;
        }, 0);
      } else loadingMore.value = true;
      const pageApi =
          current === "animal"
            ? speciesApi.getAnimalPage
            : speciesApi.getPlantPage,
        facetApi =
          current === "animal"
            ? speciesApi.getAnimalFacets
            : speciesApi.getPlantFacets;
      try {
        const results = await Promise.allSettled([
          pageApi(query),
          ...(refreshFacets ? [facetApi(facetQuery)] : []),
        ]);
        if (run !== revision) return;
        const page = results[0];
        if (page.status === "fulfilled") {
          const data: any = page.value,
            rows = (data?.list || []).map((row: any) =>
              normalize(row, current),
            );
          list.value = reset ? rows : list.value.concat(rows);
          total.value = Number(data?.total || 0);
          pageNo.value = nextPage;
          finished.value =
            list.value.length >= total.value || rows.length < pageSize;
          error.value = "";
        } else error.value = "名录加载失败，请重试。";
        if (refreshFacets) {
          const stats = results[1];
          if (stats.status === "fulfilled") {
            facets.value = (stats.value || []) as CatalogFacet[];
            facetsReady.value = true;
          } else {
            facets.value = [];
            facetsReady.value = false;
            error.value = "分类统计加载失败，请重试。";
          }
        }
      } finally {
        if (run === revision) {
          loading.value = false;
          loadingMore.value = false;
        }
      }
    };
    const reload = () => {
      selected.value = null;
      facets.value = [];
      facetsReady.value = false;
      collapsed.value = new Set();
      expanded.value = new Set();
      return loadPage(true, true);
    };
    const changeKind = (next: CatalogKind) => {
      if (kind.value === next) return;
      kind.value = next;
      keyword.value = "";
      appliedKeyword.value = "";
      taxonomySearch.value = "";
      detail.value = null;
      reload();
    };
    const switchType = (next: Tab) => {
      if (next === type.value) return;
      type.value = next;
      drawer.value = false;
      detail.value = null;
      taxonomySearch.value = "";
      if (next !== "classification") changeKind(next);
      else if (appliedKeyword.value) {
        keyword.value = "";
        appliedKeyword.value = "";
        reload();
      }
    };
    const chooseNode = (node: CatalogNode | null) => {
      selected.value = node;
      drawer.value = false;
      collapsed.value = new Set();
      loadPage(true);
    };
    const openCategory = (node: CatalogNode) => {
      type.value = kind.value;
      chooseNode(node);
    };
    const toggleNode = (node: CatalogNode) => {
      const next = new Set(expanded.value);
      next.has(node.key) ? next.delete(node.key) : next.add(node.key);
      expanded.value = next;
    };
    const toggleSection = (key: string) => {
      const next = new Set(collapsed.value);
      next.has(key) ? next.delete(key) : next.add(key);
      collapsed.value = next;
    };
    const onSearch = () => {
      if (type.value === "classification") return;
      appliedKeyword.value = keyword.value.trim();
      collapsed.value = new Set();
      loadPage(true, true);
    };
    const clearSearch = () => {
      searchText.value = "";
      if (type.value !== "classification") onSearch();
    };
    const quickLabel = (node: CatalogNode) =>
      (
        ({
          鸟纲: "鸟类",
          哺乳纲: "兽类",
          两栖纲: "两栖类",
          爬行纲: "爬行类",
        }) as Record<string, string>
      )[node.name] || node.name;
    const openDetail = (item: any) => {
      detail.value = { kind: kind.value, id: item.id, name: item.chineseName };
    };
    loadPage(true, true);
    return {
      tabs,
      type,
      kind,
      searchText,
      taxonomySearch,
      list,
      total,
      loading,
      loadingMore,
      error,
      finished,
      drawer,
      selected,
      expanded,
      collapsed,
      detail,
      failedImages,
      scrollTop,
      facetTotal,
      facetsReady,
      quickNodes,
      visibleTree,
      sections,
      switchType,
      changeKind,
      chooseNode,
      openCategory,
      toggleNode,
      toggleSection,
      onSearch,
      clearSearch,
      quickLabel,
      openDetail,
      openNew: () => uni.navigateTo({ url: speciesRoute(kind.value) }),
      openSubmissions: () => uni.navigateTo({ url: "/pages/submission/list" }),
      reload,
      refreshCatalog: () => {
        if (!detail.value && !loading.value) return loadPage(true, true);
      },
      retryLoad: () => loadPage(true, true),
      loadMore: () => loadPage(),
    };
  },
});
</script>

<style scoped>
.species-lib {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 0;
  background: #f3f6f0;
  color: #29482f;
}
button {
  margin: 0;
  padding: 0;
  line-height: 1.4;
  font-size: inherit;
  border: 0;
  border-radius: 0;
  background: transparent;
}
button::after {
  border: 0;
}
.lib-header {
  padding: 12px 14px 0;
  background: #f8faf6;
  border-bottom: 1px solid #e0e8da;
  flex-shrink: 0;
}
.catalog-nav {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
}
.catalog-nav .catalog-add {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  flex-shrink: 0;
  background: #296441;
  color: #fff;
  border-radius: 11px;
  padding: 0 13px;
  height: 44px;
  font-size: 14px;
  font-weight: 600;
}
.catalog-add text { font-size: 19px; font-weight: 400; }
.catalog-add:active { background: #204f34; }
.result-bar .to-submissions {
  font-size: 12px;
  color: #2c6742;
  padding: 4px 0 4px 8px;
  font-weight: 600;
}
.seg {
  flex: 1;
  min-width: 0;
  display: flex;
  gap: 4px;
  padding: 4px;
  background: #e9eee4;
  border-radius: 12px;
}
.seg button {
  flex: 1;
  padding: 9px 0;
  border-radius: 9px;
  color: #7e8e74;
  font-size: 14px;
  font-weight: 650;
}
.seg .active {
  background: white;
  color: #32633d;
  box-shadow: 0 2px 5px #21401810;
}
.search {
  display: flex;
  align-items: center;
  gap: 8px;
  background: white;
  padding: 10px;
  border: 1px solid #dde6d5;
  border-radius: 10px;
}
.search input {
  flex: 1;
  min-width: 0;
  font-size: 12px;
}
.search button {
  color: #66835a;
  font-size: 14px;
}
.search .search-submit {
  font-size: 12px;
  border-left: 1px solid #e4eadd;
  padding-left: 8px;
}
.quick-scroll {
  width: 100%;
  white-space: nowrap;
  margin-top: 12px;
}
.quick-list {
  display: flex;
  gap: 7px;
  padding-bottom: 10px;
}
.quick-list button {
  flex-shrink: 0;
  border: 1px solid #dae4d1;
  background: white;
  border-radius: 18px;
  padding: 6px 11px;
  font-size: 12px;
  color: #7a8c6d;
}
.quick-list button text {
  font-size: 10px;
  opacity: 0.7;
  margin-left: 3px;
}
.quick-list .chosen {
  background: #34673e;
  color: white;
  border-color: #34673e;
}
.filter-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 5px 0 11px;
}
.current-path {
  min-width: 0;
  flex: 1;
  font-size: 12px;
  line-height: 1.6;
  overflow-wrap: anywhere;
}
.current-path text {
  display: block;
}
.current-path text:first-child {
  font-size: 10px;
  color: #97a38b;
}
.filter-button {
  flex-shrink: 0;
  border: 1px solid #dce6d2;
  border-radius: 7px;
  padding: 7px 9px;
  background: white;
  font-size: 11px;
  color: #527748;
}
.result-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 0;
  border-top: 1px solid #e5ebde;
  font-size: 10px;
  color: #8c9c7f;
}
.result-number {
  font-size: 12px;
  color: #44733c;
  font-weight: 700;
}
.result-bar button {
  font-size: 10px;
  color: #467c3e;
}
.lib-scroll {
  height: 0;
  flex: 1;
  min-height: 0;
  box-sizing: border-box;
  width: 100%;
  padding: 12px 12px 0;
}
.lib-tip {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  text-align: center;
  font-size: 13px;
  color: #8b9e7b;
  padding: 60px 15px;
}
.muted {
  font-size: 11px;
  color: #a2af96;
}
.family-section {
  background: white;
  border: 1px solid #e1e8d9;
  border-radius: 13px;
  overflow: hidden;
  margin-bottom: 13px;
}
.family-heading {
  display: flex;
  align-items: center;
  gap: 9px;
  background: #eaf0e1;
  padding: 12px;
}
.heading-main {
  flex: 1;
  min-width: 0;
}
.heading-main > view {
  display: flex;
  gap: 7px;
  align-items: center;
}
.section-mark {
  flex-shrink: 0;
  background: #d7e4ca;
  padding: 3px 5px;
  border-radius: 4px;
  font-size: 9px;
  color: #72905c;
}
.family-name {
  font-weight: 700;
  font-size: 15px;
  overflow-wrap: anywhere;
}
.family-path {
  display: block;
  margin-top: 5px;
  color: #8b9d7b;
  font-size: 10px;
}
.family-count {
  flex-shrink: 0;
  display: flex;
  gap: 10px;
  font-size: 11px;
  color: #7e956a;
}
.genus-heading {
  background: #fafbf7;
  border-top: 1px solid #edf1e6;
  padding: 8px 12px;
  font-size: 11px;
  color: #6e885a;
  font-weight: 650;
}
.genus-heading text {
  font-size: 9px;
  color: #a5b295;
  margin-left: 5px;
  font-weight: 400;
}
.species-row {
  display: flex;
  align-items: center;
  gap: 11px;
  margin: 0 12px;
  padding: 13px 0;
  border-top: 1px solid #eef1e8;
  min-height: 94px;
}
.sp-thumb {
  width: 66px;
  height: 78px;
  flex-shrink: 0;
  border-radius: 9px;
  overflow: hidden;
  background: #f0f3e9;
}
.sp-thumb image {
  width: 100%;
  height: 100%;
}
.thumb-empty {
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 3px;
  color: #b0bc9f;
}
.thumb-empty text:first-child {
  font-size: 29px;
  color: #8da776;
}
.thumb-empty text:last-child {
  font-size: 9px;
}
.sp-info {
  min-width: 0;
  flex: 1;
}
.sp-name {
  display: block;
  font-size: 15px;
  font-weight: 650;
  line-height: 1.5;
  overflow-wrap: anywhere;
}
.sp-latin {
  display: block;
  font-size: 10px;
  line-height: 1.4;
  color: #97a18b;
  font-style: italic;
  margin-top: 3px;
  overflow-wrap: anywhere;
}
.sp-taxonomy {
  display: block;
  font-size: 10px;
  line-height: 1.5;
  color: #83986e;
  margin-top: 4px;
  overflow-wrap: anywhere;
}
.sp-protect {
  display: inline-block;
  background: #faf0dd;
  color: #a17c44;
  padding: 2px 5px;
  font-size: 9px;
  line-height: 1.5;
  border-radius: 4px;
  margin-top: 5px;
}
.detail-arrow {
  color: #b2bea4;
  font-size: 23px;
}
.lib-more {
  text-align: center;
  padding: 15px 0;
  font-size: 11px;
  color: #9ca98f;
}
.lib-more button {
  display: inline-block;
  padding: 8px 20px;
  border: 1px solid #dce5d2;
  border-radius: 20px;
  color: #648554;
  background: white;
}
.lib-bottom-pad {
  height: 25px;
}
.error-banner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 10px 14px;
  font-size: 12px;
  background: #fff4e5;
  color: #a17749;
}
.error-banner button {
  flex-shrink: 0;
  padding: 3px 8px;
  border: 1px solid #dab58a;
  border-radius: 6px;
}
.tree-kind-tabs {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 12px 0;
}
.tree-kind-tabs button {
  border: 1px solid #dce6d2;
  border-radius: 15px;
  padding: 6px 12px;
  color: #7e9669;
  font-size: 12px;
}
.tree-kind-tabs .chosen {
  background: #e2ecd7;
  color: #4c763b;
  border-color: #b2c99d;
}
.tree-kind-tabs > text {
  font-size: 10px;
  color: #9ba98d;
  margin-left: auto;
}
.directory-intro {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin: 4px 0 12px;
  font-size: 13px;
  font-weight: 650;
}
.directory-intro text:last-child {
  font-weight: 400;
  font-size: 10px;
  color: #91a080;
}
.taxonomy-row {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 6px 8px;
  min-height: 61px;
  box-sizing: border-box;
  background: white;
  border-bottom: 1px solid #edf2e6;
}
.taxonomy-row.selected {
  background: #eef6e6;
}
.tree-toggle {
  flex-shrink: 0;
  width: 23px;
  height: 31px;
  line-height: 31px;
  color: #839d6c;
  font-size: 16px;
}
.taxonomy-info {
  min-width: 0;
  flex: 1;
  padding: 6px 0;
}
.taxonomy-info > view {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  font-weight: 600;
  overflow-wrap: anywhere;
}
.rank-label {
  flex-shrink: 0;
  border: 1px solid #e1e9d8;
  border-radius: 4px;
  padding: 2px 4px;
  font-size: 9px;
  font-weight: 400;
  color: #96a784;
}
.taxon-path {
  display: block;
  font-size: 9px;
  color: #a6b297;
  overflow-wrap: anywhere;
  margin-top: 4px;
}
.taxon-count {
  flex-shrink: 0;
  color: #809b69;
  font-size: 10px;
  padding: 8px 0 8px 5px;
}
.drawer-mask {
  position: fixed;
  inset: 0;
  z-index: 80;
  background: #17331f66;
  display: flex;
  align-items: flex-end;
}
.filter-drawer {
  width: 100%;
  max-height: 82vh;
  background: #f9fbf6;
  border-radius: 20px 20px 0 0;
  display: flex;
  flex-direction: column;
  padding-bottom: env(safe-area-inset-bottom);
}
.drawer-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 18px 18px 12px;
}
.drawer-header > view text {
  display: block;
  font-size: 17px;
  font-weight: 700;
}
.drawer-header > view text:last-child {
  font-size: 11px;
  font-weight: 400;
  color: #96a58a;
  margin-top: 5px;
}
.drawer-header > button {
  padding: 5px;
  font-size: 25px;
  color: #91a87c;
}
.drawer-search {
  display: flex;
  gap: 8px;
  margin: 0 15px 9px;
  padding: 10px 12px;
  background: white;
  border: 1px solid #dfe8d6;
  border-radius: 10px;
}
.drawer-search input {
  flex: 1;
  min-width: 0;
  font-size: 12px;
}
.drawer-search button {
  font-size: 11px;
  color: #819a6b;
}
.all-classifications {
  display: flex;
  justify-content: space-between;
  padding: 12px 0;
  margin: 0 15px;
  font-size: 12px;
  color: #5c814a;
}
.all-classifications text {
  font-size: 11px;
  color: #99ac86;
}
.drawer-scroll {
  height: 50vh;
  min-height: 150px;
  width: 100%;
  box-sizing: border-box;
  padding: 0 12px 15px;
}
</style>
