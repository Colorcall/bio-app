import request from '@/config/axios'

export interface WebsiteConfigVO {
  id?: number
  websiteName: string
  websiteLogo?: string
  websiteDescription?: string
  bannerTitle?: string
  bannerSubtitle?: string
  reserveIntro?: string
  reserveAddress?: string
  reserveInfoBackgroundImage?: string
  aboutContent?: string
  aboutSubtitle?: string
  aboutPageHeroImage?: string
  mission?: string
  vision?: string
  coreValues?: string
  missionVision?: string
  establishmentYear?: string
  footerIntro?: string
  contactEmail?: string
  contactPhone?: string
  openHours?: string
  copyrightText?: string
  
  // 首页统计卡片配置
  statCard1Title?: string
  statCard1Description?: string
  statCard1Icon?: string
  statCard1IconColor?: string
  statCard1Image?: string
  
  statCard2Title?: string
  statCard2Description?: string
  statCard2Icon?: string
  statCard2IconColor?: string
  statCard2Image?: string
  
  statCard3Title?: string
  statCard3Description?: string
  statCard3Icon?: string
  statCard3IconColor?: string
  statCard3Image?: string
  
  statCard4Title?: string
  statCard4Description?: string
  statCard4Icon?: string
  statCard4IconColor?: string
  statCard4Image?: string
}

// 获取网站配置
export const getWebsiteConfig = async () => {
  return await request.get({ url: `/portal/website-config/get` })
}

// 保存网站配置
export const saveWebsiteConfig = async (data: WebsiteConfigVO) => {
  return await request.post({ url: `/portal/website-config/save`, data })
}
