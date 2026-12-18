import { useAuthStore } from '@/store/auth';
import { buildAdminApiUrl } from '@/config';

export const fileApi = {
  uploadFile: async (filePath: string, species?: 'animal' | 'plant'): Promise<string> => {
    const { token, tenantId } = useAuthStore();
    let temporaryUrl = '';
    // H5 暂存附件保存的是文件内容，上传前恢复为可供 uni.uploadFile 读取的 URL。
    // #ifdef H5
    if (filePath.startsWith('data:')) {
      const blob = await fetch(filePath).then(response => response.blob());
      temporaryUrl = URL.createObjectURL(blob);
      filePath = temporaryUrl;
    }
    // #endif
    try {
    return await new Promise<string>((resolve, reject) => {
      let finalUrl: string;
      try {
        finalUrl = buildAdminApiUrl(species ? '/app/submission/species/photo?kind=' + species : '/infra/file/upload');
      } catch (error) {
        const message = error instanceof Error ? error.message : '后端地址配置错误';
        uni.showToast({ title: message, icon: 'none', duration: 3500 });
        reject(error);
        return;
      }

      uni.uploadFile({
        url: finalUrl,
        filePath,
        name: 'file',
        timeout: 20000,
        header: {
          'Authorization': 'Bearer ' + token,
          'tenant-id': tenantId?.toString()
        },
        success: (res) => {
          if (res.statusCode === 200) {
            try {
              const data = JSON.parse(res.data);
              if (data.code === 0) {
                if (typeof data.data !== 'string' || !/^https?:\/\//.test(data.data)) {
                  reject(new Error('上传未返回有效图片地址，请重试；本地附件仍保留。'));
                  return;
                }
                resolve(data.data);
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
    } finally {
      // #ifdef H5
      if (temporaryUrl) URL.revokeObjectURL(temporaryUrl);
      // #endif
    }
  }
};
