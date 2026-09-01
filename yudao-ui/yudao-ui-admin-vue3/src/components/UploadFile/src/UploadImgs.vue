<template>
  <div class="upload-box">
    <el-upload
      v-model:file-list="fileList"
      :accept="fileType.join(',')"
      :action="uploadUrl"
      :before-upload="beforeUpload"
      :class="['upload', drag ? 'no-border' : '']"
      :disabled="disabled"
      :drag="drag"
      :http-request="httpRequest"
      :limit="limit"
      :multiple="true"
      :on-error="uploadError"
      :on-exceed="handleExceed"
      :on-success="uploadSuccess"
      list-type="picture-card"
    >
      <div class="upload-empty">
        <slot name="empty">
          <Icon icon="ep:plus" />
          <!-- <span>请上传图片</span> -->
        </slot>
      </div>
      <template #file="{ file }">
        <!-- 视频文件预览 -->
        <div v-if="isVideoFile(file)" class="upload-video">
          <video :src="file.url" class="upload-video-preview" preload="metadata" muted>
            您的浏览器不支持视频预览
          </video>
          <div class="video-overlay">
            <Icon icon="ep:video-play" class="video-icon" />
            <span class="video-label">视频文件</span>
          </div>
        </div>
        <!-- 图片文件预览 -->
        <img v-else :src="file.url" class="upload-image" />
        
        <div class="upload-handle" @click.stop>
          <div v-if="!disabled" class="handle-icon" @click="isVideoFile(file) ? handleVideoPreview(file) : imagePreview(file.url!)">
            <Icon icon="ep:view" />
            <span>预览</span>
          </div>
          <div v-if="!disabled" class="handle-icon" @click="handleRemove(file)">
            <Icon icon="ep:delete" />
            <span>移除</span>
          </div>
        </div>
      </template>
    </el-upload>
    <div class="el-upload__tip">
      <slot name="tip"></slot>
    </div>
  </div>
</template>
<script lang="ts" setup>
import { nextTick } from 'vue'
import type { UploadFile, UploadProps, UploadUserFile } from 'element-plus'
import { ElNotification } from 'element-plus'
import { createImageViewer } from '@/components/ImageViewer'

import { propTypes } from '@/utils/propTypes'
import { useUpload } from '@/components/UploadFile/src/useUpload'

defineOptions({ name: 'UploadImgs' })

const message = useMessage() // 消息弹窗

// 检查是否为视频文件
const isVideoFile = (file: UploadFile) => {
  if (!file.url) return false
  const videoExtensions = ['.mp4', '.avi', '.mov', '.wmv', '.flv', '.webm', '.mkv', '.m4v', '.3gp', '.ogg', '.ogv']
  const fileUrl = file.url.toLowerCase()
  return videoExtensions.some(ext => fileUrl.includes(ext)) || 
         (file.raw && file.raw.type && file.raw.type.startsWith('video/'))
}

// 查看图片
const imagePreview = (imgUrl: string) => {
  createImageViewer({
    zIndex: 9999999,
    urlList: [imgUrl]
  })
}

// 视频预览
const handleVideoPreview = (file: UploadFile) => {
  if (!file.url) return
  
  const fileName = file.name || `视频文件`
  const newWindow = window.open('', '_blank', 'width=800,height=600')
  if (newWindow) {
    const htmlContent = `
      <!DOCTYPE html>
      <html>
      <head>
        <title>${fileName} - 视频预览</title>
        <meta charset="UTF-8">
        <style>
          body { margin: 0; padding: 20px; background: #f5f5f5; font-family: Arial, sans-serif; }
          .container { background: white; padding: 20px; border-radius: 8px; box-shadow: 0 2px 10px rgba(0,0,0,0.1); max-width: 750px; margin: 0 auto; }
          video { width: 100%; max-height: 400px; background: #000; border-radius: 4px; }
          .info { margin-top: 10px; padding: 10px; background: #f8f9fa; border-radius: 4px; font-size: 12px; color: #666; }
        </style>
      </head>
      <body>
        <div class="container">
          <h3>${fileName}</h3>
          <video controls preload="metadata">
            <source src="${file.url}" type="video/mp4">
            您的浏览器不支持视频播放
          </video>
          <div class="info">
            文件名: ${fileName}<br/>
            URL: ${file.url}
          </div>
        </div>
      </body>
      </html>
    `
    newWindow.document.write(htmlContent)
    newWindow.document.close()
  }
}

type FileTypes =
  | 'image/apng'
  | 'image/bmp'
  | 'image/gif'
  | 'image/jpeg'
  | 'image/pjpeg'
  | 'image/png'
  | 'image/svg+xml'
  | 'image/tiff'
  | 'image/webp'
  | 'image/x-icon'

const props = defineProps({
  modelValue: propTypes.oneOfType<string | string[]>([String, Array<String>]).isRequired,
  drag: propTypes.bool.def(true), // 是否支持拖拽上传 ==> 非必传（默认为 true）
  disabled: propTypes.bool.def(false), // 是否禁用上传组件 ==> 非必传（默认为 false）
  limit: propTypes.number.def(5), // 最大图片上传数 ==> 非必传（默认为 5张）
  fileSize: propTypes.number.def(5), // 图片大小限制 ==> 非必传（默认为 5M）
  fileType: propTypes.array.def(['image/jpeg', 'image/png', 'image/gif']), // 图片类型限制 ==> 非必传（默认为 ["image/jpeg", "image/png", "image/gif"]）
  height: propTypes.string.def('150px'), // 组件高度 ==> 非必传（默认为 150px）
  width: propTypes.string.def('150px'), // 组件宽度 ==> 非必传（默认为 150px）
  borderradius: propTypes.string.def('8px') // 组件边框圆角 ==> 非必传（默认为 8px）
})

const { uploadUrl, httpRequest } = useUpload()

const fileList = ref<UploadUserFile[]>([])
const uploadNumber = ref<number>(0)
const uploadList = ref<UploadUserFile[]>([])
/**
 * @description 文件上传之前判断
 * @param rawFile 上传的文件
 * */
const beforeUpload: UploadProps['beforeUpload'] = (rawFile) => {
  const imgSize = rawFile.size / 1024 / 1024 < props.fileSize
  const imgType = props.fileType
  if (!imgType.includes(rawFile.type as FileTypes))
    ElNotification({
      title: '温馨提示',
      message: '上传图片不符合所需的格式！',
      type: 'warning'
    })
  if (!imgSize)
    ElNotification({
      title: '温馨提示',
      message: `上传图片大小不能超过 ${props.fileSize}M！`,
      type: 'warning'
    })
  uploadNumber.value++
  return imgType.includes(rawFile.type as FileTypes) && imgSize
}

// 图片上传成功
interface UploadEmits {
  (e: 'update:modelValue', value: string[]): void
}

const emit = defineEmits<UploadEmits>()
const uploadSuccess: UploadProps['onSuccess'] = (res: any): void => {
  message.success('上传成功')
  // 删除自身
  const index = fileList.value.findIndex((item) => item.response?.data === res.data)
  fileList.value.splice(index, 1)
  uploadList.value.push({ name: res.data, url: res.data })
  if (uploadList.value.length == uploadNumber.value) {
    fileList.value.push(...uploadList.value)
    uploadList.value = []
    uploadNumber.value = 0
    emitUpdateModelValue()
  }
}

// 监听模型绑定值变动
watch(
  () => props.modelValue,
  (val: string | string[]) => {
    console.log('UploadImgs接收到新的modelValue:', val, '类型:', typeof val)
    
    // 处理空值情况
    if (!val || val === '' || (Array.isArray(val) && val.length === 0)) {
      console.log('modelValue为空，清空fileList')
      fileList.value = []
      return
    }

    // 处理数组值
    if (Array.isArray(val)) {
      console.log('modelValue是数组，长度:', val.length)
      fileList.value = val.map((url) => ({ 
        name: url.substring(url.lastIndexOf('/') + 1), 
        url 
      }))
      return
    }

    // 处理字符串值（可能是逗号分隔的URL）
    if (typeof val === 'string' && val.trim()) {
      console.log('modelValue是字符串，处理逗号分隔的URL')
      const urls = val.split(',').filter(url => url && url.trim())
      fileList.value = urls.map((url) => ({ 
        name: url.substring(url.lastIndexOf('/') + 1), 
        url: url.trim() 
      }))
      return
    }

    // 其他情况清空
    console.log('modelValue格式无法识别，清空fileList')
    fileList.value = []
  },
  { immediate: true, deep: true }
)
// 发送图片链接列表更新
const emitUpdateModelValue = () => {
  let result: string[] = fileList.value.map((file) => file.url!)
  emit('update:modelValue', result)
}
// 删除图片
const handleRemove = (uploadFile: UploadFile) => {
  console.log('🗑️ 删除图片请求:', {
    targetUrl: uploadFile.url,
    targetName: uploadFile.name,
    currentCount: fileList.value.length
  })
  
  // 找到要删除的图片索引
  const targetIndex = fileList.value.findIndex(item => item.url === uploadFile.url)
  if (targetIndex === -1) {
    console.log('❌ 未找到要删除的图片')
    return
  }
  
  console.log('📍 找到目标图片，索引:', targetIndex)
  
  // 创建新的文件列表（避免直接修改原数组）
  const newFileList = [...fileList.value]
  newFileList.splice(targetIndex, 1)
  
  console.log('✅ 删除成功:', {
    删除前: fileList.value.length,
    删除后: newFileList.length,
    剩余图片: newFileList.map(f => f.url)
  })
  
  // 更新内部文件列表
  fileList.value = newFileList
  
  // 立即发送更新到父组件
  nextTick(() => {
    const urlList = newFileList.map(file => file.url!)
    console.log('📤 发送给父组件:', urlList)
    emit('update:modelValue', urlList)
  })
}

// 图片上传错误提示：兼容后端已返回成功但 el-upload 仍触发 on-error 的场景
const uploadError: UploadProps['onError'] = (err: any) => {
  const res: any = err?.response?.data ?? err

  // 如果后端其实返回了正常的 { code: 0, data: url }，则按成功处理
  if (res && typeof res === 'object' && res.code === 0 && res.data) {
    uploadSuccess(res as any)
    return
  }

  ElNotification({
    title: '温馨提示',
    message: '图片上传失败，请您重新上传！',
    type: 'error'
  })
}

// 文件数超出提示
const handleExceed = () => {
  ElNotification({
    title: '温馨提示',
    message: `当前最多只能上传 ${props.limit} 张图片，请移除后上传！`,
    type: 'warning'
  })
}
</script>

<style lang="scss" scoped>
.is-error {
  .upload {
    :deep(.el-upload--picture-card),
    :deep(.el-upload-dragger) {
      border: 1px dashed var(--el-color-danger) !important;

      &:hover {
        border-color: var(--el-color-primary) !important;
      }
    }
  }
}

:deep(.disabled) {
  .el-upload--picture-card,
  .el-upload-dragger {
    cursor: not-allowed;
    background: var(--el-disabled-bg-color) !important;
    border: 1px dashed var(--el-border-color-darker);

    &:hover {
      border-color: var(--el-border-color-darker) !important;
    }
  }
}

.upload-box {
  .no-border {
    :deep(.el-upload--picture-card) {
      border: none !important;
    }
  }

  :deep(.upload) {
    .el-upload-dragger {
      display: flex;
      align-items: center;
      justify-content: center;
      width: 100%;
      height: 100%;
      padding: 0;
      overflow: hidden;
      border: 1px dashed var(--el-border-color-darker);
      border-radius: v-bind(borderradius);

      &:hover {
        border: 1px dashed var(--el-color-primary);
      }
    }

    .el-upload-dragger.is-dragover {
      background-color: var(--el-color-primary-light-9);
      border: 2px dashed var(--el-color-primary) !important;
    }

    .el-upload-list__item,
    .el-upload--picture-card {
      width: v-bind(width);
      height: v-bind(height);
      background-color: transparent;
      border-radius: v-bind(borderradius);
    }

    .upload-image {
      width: 100%;
      height: 100%;
      object-fit: contain;
    }

    .upload-video {
      position: relative;
      width: 100%;
      height: 100%;
      
      .upload-video-preview {
        width: 100%;
        height: 100%;
        object-fit: cover;
        border-radius: v-bind(borderradius);
      }
      
      .video-overlay {
        position: absolute;
        top: 50%;
        left: 50%;
        transform: translate(-50%, -50%);
        display: flex;
        flex-direction: column;
        align-items: center;
        color: white;
        text-shadow: 0 1px 3px rgba(0,0,0,0.8);
        pointer-events: none;
        
        .video-icon {
          font-size: 24px;
          margin-bottom: 4px;
        }
        
        .video-label {
          font-size: 10px;
          white-space: nowrap;
        }
      }
    }

    .upload-handle {
      position: absolute;
      top: 0;
      right: 0;
      display: flex;
      width: 100%;
      height: 100%;
      cursor: pointer;
      background: rgb(0 0 0 / 60%);
      opacity: 0;
      box-sizing: border-box;
      transition: var(--el-transition-duration-fast);
      align-items: center;
      justify-content: center;

      .handle-icon {
        display: flex;
        flex-direction: column;
        align-items: center;
        justify-content: center;
        padding: 0 6%;
        color: aliceblue;

        .el-icon {
          margin-bottom: 15%;
          font-size: 140%;
        }

        span {
          font-size: 100%;
        }
      }
    }

    .el-upload-list__item {
      &:hover {
        .upload-handle {
          opacity: 1;
        }
      }
    }

    .upload-empty {
      display: flex;
      flex-direction: column;
      align-items: center;
      font-size: 12px;
      line-height: 30px;
      color: var(--el-color-info);

      .el-icon {
        font-size: 28px;
        color: var(--el-text-color-secondary);
      }
    }
  }

  .el-upload__tip {
    line-height: 15px;
    text-align: center;
  }
}
</style>
