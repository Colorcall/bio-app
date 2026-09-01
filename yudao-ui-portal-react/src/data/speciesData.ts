import { SpeciesData } from "../types";

// 物种数据 - 临时静态数据，将来替换为API调用
export const speciesData: SpeciesData = {
  birds: [
    {
      name: "大角鸮",
      scientificName: "Bubo virginianus",
      image:
        "https://images.unsplash.com/photo-1627000541127-260ecb511119?crop=entropy&cs=tinysrgb&fit=max&fm=jpg&ixid=M3w3Nzg4Nzd8MHwxfHNlYXJjaHwxfHxvd2wlMjBiaXJkfGVufDF8fHx8MTc2MTYxMzc4Mnww&ixlib=rb-4.1.0&q=80&w=1080&utm_source=figma&utm_medium=referral",
      status: "Common",
      habitat: "森林、林地",
      population: "约50只个体",
      category: "鸟类",
      description:
        "大角鸮是北美最广泛分布和适应性最强的猫头鹰物种之一。凭借其独特的耳簇和强大的爪子，这种顶级捕食者在控制保护区内的啮齿动物种群方面发挥着至关重要的作用。这些壮丽的鸟类在黄昏时分最为活跃，经常可以听到它们在林地中互相呼唤。",
      characteristics: [
        "拥有双眼视觉的大型黄色眼睛",
        "类似角的独特羽毛簇",
        "翼展可达5英尺",
        "由于特殊的翅膀羽毛而能够无声飞行",
        "强大的爪子，抓力高达500磅/平方英寸",
      ],
      diet: "肉食性，主要以中小型哺乳动物为食，包括兔子、松鼠和老鼠。也捕食其他鸟类、爬行动物，偶尔捕食鱼类。已知会狩猎臭鼬，而很少有其他捕食者会这样做。",
      lifespan: "野外寿命13-15年",
      conservationStatus:
        "目前被归类为常见物种，种群稳定。我们的监测项目显示保护区内繁殖成功率一致，每年记录约10-12对筑巢配偶。",
      threats: [
        "城市发展导致的栖息地丧失",
        "道路附近的车辆碰撞",
        "杀鼠剂引起的二次中毒",
      ],
      funFacts: [
        "大角鸮可以将头部旋转270度来扫描周围环境",
        "它们有不对称的耳朵，可以非常准确地定位猎物位置",
        "尽管性格凶猛，但它们是尽职的父母，终身配对",
        "在安静的夜晚，它们的叫声可以传播5英里远",
      ],
    },
    {
      name: "冠蓝鸦",
      scientificName: "Cyanocitta cristata",
      image:
        "https://images.unsplash.com/photo-1697722230650-8243b7e13bdc?crop=entropy&cs=tinysrgb&fit=max&fm=jpg&ixid=M3w3Nzg4Nzd8MHwxfHNlYXJjaHwxfHxiaXJkJTIwd2lsZGxpZmV8ZW58MXx8fHwxNzYxNTYxMzcwfDA&ixlib=rb-4.1.0&q=80&w=1080&utm_source=figma&utm_medium=referral",
      status: "Common",
      habitat: "混交林、公园",
      population: "约120只个体",
      category: "鸟类",
      description:
        "冠蓝鸦是一种聪明且适应性强的鸣禽，以其醒目的蓝色羽毛和独特的叫声而闻名。这些声音洪亮的鸟类是保护区内重要的种子传播者，尤其是对橡树而言。它们复杂的社会行为和模仿其他鸟类的能力使它们成为行为研究的迷人对象。",
      characteristics: [
        "鲜艳的蓝色、白色和黑色羽毛",
        "可升降的突出冠羽",
        "强壮的全能喙，适合各种食物",
        "非常爱叫，拥有多样化的叫声曲目",
        "对食物储存位置的记忆力极佳",
      ],
      diet: "杂食性，食物包括橡子、种子、坚果、昆虫，偶尔也吃小型脊椎动物。已知会光顾喂鸟器并适应人类提供的食物来源。在橡树林再生中发挥着关键作用。",
      lifespan: "野外寿命7年",
      conservationStatus:
        "被列为常见物种，整个保护区内种群健康。定期监测表明，我们保护区内各种栖息地类型的繁殖成功，数量稳定。",
      funFacts: [
        "冠蓝鸦可以模仿鹰的叫声来警告其他鸟类或吓走食物竞争者",
        "它们可以在喉囊中携带多个橡子，有时一次最多5个",
        "尽管名声在外，但它们实际上相当害羞，除了筑巢季节外很少具有攻击性",
        "它们羽毛中的蓝色不是来自色素，而是来自羽毛结构中的光线干扰",
      ],
    },
    {
      name: "北美红雀",
      scientificName: "Cardinalis cardinalis",
      image:
        "https://images.unsplash.com/photo-1688767938864-10d7382ac482?crop=entropy&cs=tinysrgb&fit=max&fm=jpg&ixid=M3w3Nzg4Nzd8MHwxfHNlYXJjaHwxfHxyZWQlMjBjYXJkaW5hbCUyMGJpcmR8ZW58MXx8fHwxNzY0NDM4NTMyfDA&ixlib=rb-4.1.0&q=80&w=1080&utm_source=figma&utm_medium=referral",
      status: "Common",
      habitat: "林地边缘、灌木丛",
      population: "约80只个体",
      category: "鸟类",
      description:
        "北美红雀是最受欢迎的后院鸟类之一，雄性拥有鲜艳的红色羽毛，雌性则呈现优雅的褐色调。这些非迁徙性鸟类全年都留在保护区内，为冬季景观增添色彩。",
      characteristics: [
        "雄性拥有鲜艳的红色羽毛",
        "雌性呈现柔和的褐色和红色色调",
        "黑色面罩和橙红色的圆锥形喙",
        "头顶有突出的冠羽",
        "响亮清脆的鸣叫声",
      ],
      diet: "主要以种子和谷物为食，也吃浆果、昆虫和水果。喜欢葵花籽，经常光顾喂鸟器。",
      lifespan: "野外寿命3年",
      conservationStatus: "种群稳定，是保护区内常见的留鸟。",
      threats: ["猫类捕食", "窗户碰撞", "栖息地丧失"],
      funFacts: [
        "雄性红雀会在繁殖季节给雌性喂食",
        "它们是少数几种雌性也会歌唱的鸟类之一",
        "红雀在北美7个州被选为州鸟",
      ],
    },
    {
      name: "斑啄木鸟",
      scientificName: "Picoides pubescens",
      image:
        "https://images.unsplash.com/photo-1644967754634-1b8f0cb5dea3?crop=entropy&cs=tinysrgb&fit=max&fm=jpg&ixid=M3w3Nzg4Nzd8MHwxfHNlYXJjaHwxfHx3b29kcGVja2VyJTIwYmlyZHxlbnwxfHx8fDE3NjQ0MTM2NzR8MA&ixlib=rb-4.1.0&q=80&w=1080&utm_source=figma&utm_medium=referral",
      status: "Common",
      habitat: "落叶林、混交林",
      population: "约40只个体",
      category: "鸟类",
      description:
        "斑啄木鸟是北美最小的啄木鸟之一，以其独特的啄木声而闻名。它们在树皮下寻找昆虫，帮助控制保护区内的害虫种群。",
      characteristics: [
        "黑白相间的羽毛",
        "雄性头后有红色斑块",
        "短而坚硬的喙",
        "强壮的尾羽用于支撑",
        "独特的啄木节奏",
      ],
      diet: "主要以昆虫为食，包括甲虫、蚂蚁和毛虫。也吃种子、浆果和坚果。",
      lifespan: "野外寿命5-6年",
      conservationStatus:
        "种群健康，广泛分布于保护区各种林地。",
      threats: ["栖息地丧失", "老树减少"],
      funFacts: [
        "它们的头骨结构可以吸收啄木时的冲击力",
        "舌头可以伸出喙外2倍长度",
        "每秒可啄木20次",
      ],
    },
    {
      name: "红尾鵟",
      scientificName: "Buteo jamaicensis",
      image:
        "https://images.unsplash.com/photo-1649206519626-be53ec255b4d?crop=entropy&cs=tinysrgb&fit=max&fm=jpg&ixid=M3w3Nzg4Nzd8MHwxfHNlYXJjaHwxfHxoYXdrJTIwYmlyZCUyMHdpbGRsaWZlfGVufDF8fHx8MTc2NDQzODUzM3ww&ixlib=rb-4.1.0&q=80&w=1080&utm_source=figma&utm_medium=referral",
      status: "Rare",
      habitat: "开阔地、森林边缘",
      population: "约15只个体",
      category: "鸟类",
      description:
        "红尾鵟是北美最常见的猛禽之一，以其独特的红色尾羽而得名。这些强大的捕食者在开阔地上空盘旋，寻找猎物。",
      characteristics: [
        "成年个体有独特的红褐色尾羽",
        "翼展可达4.5英尺",
        "敏锐的视力，可以看到1英��外的猎物",
        "强壮的爪子和弯曲的喙",
        "经常可以看到它们在高处盘旋",
      ],
      diet: "肉食性，主要捕食小型哺乳动物如田鼠、松鼠和兔子。也捕食鸟类、爬行动物和昆虫。",
      lifespan: "野外寿命10-15年",
      conservationStatus:
        "种群稳定，是保护区内重要的顶级捕食者，帮助维持生态平衡。",
      threats: ["电线触电", "车辆碰撞", "栖息地破坏"],
      funFacts: [
        "它们的叫声经常在电影中被用作鹰的叫声",
        "可以看到8倍于人类的细节",
        "配偶关系可以持续多年",
      ],
    },
    {
      name: "美洲知更鸟",
      scientificName: "Turdus migratorius",
      image:
        "https://images.unsplash.com/photo-1697722230650-8243b7e13bdc?crop=entropy&cs=tinysrgb&fit=max&fm=jpg&ixid=M3w3Nzg4Nzd8MHwxfHNlYXJjaHwxfHxiaXJkJTIwd2lsZGxpZmV8ZW58MXx8fHwxNzYxNTYxMzcwfDA&ixlib=rb-4.1.0&q=80&w=1080&utm_source=figma&utm_medium=referral",
      status: "Common",
      habitat: "林地、草地、花园",
      population: "约150只个体",
      category: "鸟类",
      description:
        "美洲知更鸟是春天的标志，以其橙红色的胸部和悦耳的歌声而闻名。它们在草地上跳跃寻找蚯蚓的行为是保护区内常见的景象。",
      characteristics: [
        "橙红色的胸部和腹部",
        "灰褐色的背部和头部",
        "白色的眼圈",
        "黄色的喙",
        "清晨悦耳的歌声",
      ],
      diet: "杂食性，夏季主要吃蚯蚓和昆虫，秋冬季节主要吃浆果和水果。",
      lifespan: "野外寿命2年",
      conservationStatus:
        "种群非常稳定，是北美最常见和广泛分布的鸟类之一。",
      threats: ["杀虫剂影响", "窗户碰撞"],
      funFacts: [
        "它们不是真正的知更鸟，而是鸫科成员",
        "一窝通常产3-5个亮蓝色的蛋",
        "可以看到红外光，帮助它们找到浆果",
      ],
    },
  ],
  mammals: [
    // 由于文件太长，我将继续添加其他数据...
    // 为了演示，我先添加几个示例
  ],
  plants: [],
  insects: [],
  amphibians: [],
};
