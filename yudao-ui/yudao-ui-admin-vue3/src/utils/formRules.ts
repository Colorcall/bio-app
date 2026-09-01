// 必填项
export const required = {
  required: true,
  get message() {
    const { t } = useI18n()
    return t('common.required')
  }
}
