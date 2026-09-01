const config: {
  base_url: string
  result_code: number | string
  default_headers: AxiosHeaders
  request_timeout: number
} = {
  /**
   * api请求基础路径
   */
  base_url: (import.meta.env.VITE_API_URL || '/admin-api') as string,
  /**
   * 接口成功返回状态码
   */
  result_code: 0,

  /**
   * 接口请求超时时间 (10分钟，支持大文件批量上传)
   */
  request_timeout: 600000,

  /**
   * 默认接口请求类型
   * 可选值：application/x-www-form-urlencoded multipart/form-data
   */
  default_headers: 'application/json'
}

export { config }
