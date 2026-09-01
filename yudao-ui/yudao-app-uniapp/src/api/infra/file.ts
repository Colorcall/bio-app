import { useAuthStore } from '@/store/auth';
import { envConfig } from '@/config';

// 统一从环境配置取地址，避免硬编码 127.0.0.1 导致真机/小程序上传失败
const BASE_URL = envConfig.baseUrl + '/admin-api';

export const fileApi = {
  uploadFile: (filePath: string): Promise<string> => {
    return new Promise((resolve, reject) => {
      const authStore = useAuthStore();
      
      let finalUrl = BASE_URL + '/infra/file/upload';
      // #ifdef H5
      if (import.meta.env.MODE === 'development') {
        finalUrl = '/admin-api/infra/file/upload';
      }
      // #endif

      uni.uploadFile({
        url: finalUrl,
        filePath,
        name: 'file',
        header: {
          'Authorization': 'Bearer ' + authStore.token,
          'tenant-id': authStore.tenantId?.toString()
        },
        success: (res) => {
          if (res.statusCode === 200) {
            try {
              const data = JSON.parse(res.data);
              if (data.code === 0) {
                resolve(data.data); // data.data is the URL string
              } else {
                reject(new Error(data.msg));
              }
            } catch (e) {
              reject(new Error('解析上传响应失败'));
            }
          } else {
            reject(new Error('上传失败，HTTP ' + res.statusCode));
          }
        },
        fail: (err) => {
          reject(err);
        }
      });
    });
  }
};
