import { animalFormConfigs } from '@/pages/animal/form-config';
import { environmentConfigs } from '@/pages/environment/form-config';

export type Entry = { label: string; url: string; method?: string };
export type SurveySection = { name: string; choices: Entry[] };
const methods: Record<string, string> = {
  point_transect: '样点 / 样线 / 分区',
  measurement: '鸟体测量',
  camera: '红外相机',
  acoustic: '声纹记录',
  transect: '样线调查',
  adult_catch: '渔获物与生物学测量',
  early_resource: '早期资源',
  sonar: '声呐探测',
  mark_recap: '标记重捕',
  general: '常规观测',
  recapture: '标记重捕',
  archive: '鸟巢档案',
  observation: '单巢监测记录',
  record: '巡护监测记录'
};
const classes: Record<string, string> = {
  bird: '鸟类',
  mammal: '兽类',
  fish: '鱼类',
  amphibian: '两栖动物',
  reptile: '爬行动物',
  nest: '鸟巢监测',
  epidemic: '疫源疫病监测'
};
export const groups = ['动物', '植物', '环境'];
export const catalog: SurveySection[][] = [
  Object.keys(classes).map((key) => ({
    name: classes[key],
    choices: Object.keys(animalFormConfigs[key].methodSubTables).map((method) => ({
      method,
      label: methods[method] || animalFormConfigs[key].methodSubTables[method].title,
      url: '/pages/animal/record?animalClass=' + key + '&method=' + method
    }))
  })),
  [
    {
      name: '植物监测',
      choices: ['乔木层', '灌木层', '草本层'].map((label, i) => ({
        label,
        url: '/pages/plant/record?type=' + (i + 1)
      }))
    },
    {
      name: '样地和样方',
      choices: [
        { label: '新建样地', url: '/pages/plant/site?newForm=1' },
        { label: '新建样方', url: '/pages/plant/quadrat?newForm=1' }
      ]
    }
  ],
  [
    {
      name: '环境监测',
      choices: Object.entries(environmentConfigs).map(([type, config]) => ({
        label: config.title,
        url: '/pages/environment/record?type=' + type
      }))
    }
  ]
];
export function openSurvey(url: string) {
  if (catalog.some((sections) => sections.some((section) => section.choices.some((x) => x.url === url))))
    uni.navigateTo({ url: url + '&trial=1' });
}
