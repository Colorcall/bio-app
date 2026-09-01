import { Layout } from '@/utils/routerHelper'

// Import Bio components directly to avoid dynamic import issues
import SpeciesAnimal from '@/views/bio/species/animals/index.vue'
import SpeciesPlant from '@/views/bio/species/plant/index.vue'
import SpeciesFungi from '@/views/bio/species/fungi/index.vue'
import TaxonomyClassification from '@/views/bio/taxonomy/classification/index.vue'
import TaxonomyKingdom from '@/views/bio/taxonomy/kingdom/index.vue'

// Bio module routes
export const bioRoutes: AppRouteRecordRaw = {
  path: '/bio',
  component: Layout,
  redirect: '/bio/species/animal',
  name: 'Bio',
  meta: {
    title: '生物多样性',
    icon: 'ep:cherry',
    orderNo: 101
  },
  children: [
    {
      path: 'species/animal',
      component: SpeciesAnimal,
      name: 'BioAnimals',
      meta: {
        title: '动物管理',
        icon: 'ep:mouse',
        noCache: true
      }
    },
    {
      path: 'species/plant',
      component: SpeciesPlant,
      name: 'BioPlants',
      meta: {
        title: '植物管理',
        icon: 'ep:orange',
        noCache: true
      }
    },
    {
      path: 'species/fungi',
      component: SpeciesFungi,
      name: 'BioFungi',
      meta: {
        title: '真菌管理',
        icon: 'ep:collection',
        noCache: true
      }
    },
    {
      path: 'taxonomy',
      name: 'BioTaxonomy',
      meta: {
        title: '分类管理',
        icon: 'ep:menu',
        alwaysShow: true
      },
      children: [
        {
          path: 'classification',
          component: TaxonomyClassification,
          name: 'BioTaxonomyClassification',
          meta: {
            title: '分类层级',
            icon: 'ep:grid',
            noCache: true
          }
        },
        {
          path: 'kingdom',
          component: TaxonomyKingdom,
          name: 'BioTaxonomyKingdom',
          meta: {
            title: '界管理',
            icon: 'ep:folder',
            noCache: true
          }
        }
      ]
    }
  ]
}

export default bioRoutes
