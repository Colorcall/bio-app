<script lang="ts">
import { startReconnect, setForeground } from './utils/reconnect';
import { defineComponent } from 'vue';

export default defineComponent({
  onLaunch() {
    startReconnect();
    console.log('App Launch - 生物多样性移动监测 App 已启动');
  },
  onShow() {
    setForeground(true);
    console.log('App Show - 进入前台运行');
  },
  onHide() {
    setForeground(false);
    console.log('App Hide - 退入后台运行');
  }
});
</script>

<style>
@import './styles/field-theme.css';
/* #ifdef H5 */
/* Map controls and spatial previews sit above ordinary page content. */
uni-modal, uni-toast { z-index: 10000 !important; }
/* #endif */
/* 全局公共样式 */
page {
  background-color: #f6f8f6;
  font-family: -apple-system, BlinkMacSystemFont, 'SF Pro Text', 'Helvetica Neue', Arial, sans-serif;
  font-size: 28rpx;
  color: #2c3e50;
  line-height: 1.6;
}

/* 现代卡片设计 (Glassmorphism / Card) */
.card-panel {
  background: #ffffff;
  border-radius: 16rpx;
  padding: 24rpx;
  margin-bottom: 20rpx;
  box-shadow: 0 4rpx 20rpx rgba(46, 125, 50, 0.03);
  border: 1rpx solid rgba(46, 125, 50, 0.05);
  transition: all 0.2s ease;
}

.card-panel:active {
  transform: translateY(2rpx);
  box-shadow: 0 2rpx 10rpx rgba(46, 125, 50, 0.01);
}

/* 按钮高保真交互微动画 */
.btn-hover {
  opacity: 0.85;
  transform: scale(0.97);
  transition: all 0.1s cubic-bezier(0.25, 0.8, 0.25, 1);
}

/* 辅助定位图标、输入框基础样式 */
input, textarea {
  box-sizing: border-box;
}

/* 多租户选择下拉/胶囊标记 */
.tenant-badge {
  background-color: rgba(46, 125, 50, 0.1);
  color: #2e7d32;
  font-size: 22rpx;
  font-weight: 500;
  padding: 4rpx 16rpx;
  border-radius: 20rpx;
}
</style>
