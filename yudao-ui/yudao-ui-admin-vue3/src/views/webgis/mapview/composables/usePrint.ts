import { ref, reactive, watch, toRaw } from 'vue';

export interface PrintOptions {
  format: string;
  width: number;
  height: number;
  showScale: boolean;
  showLegend: boolean;
  showTitle: boolean;
  title: string;
  orientation: string;
  paperSize: string;
  dpi: number;
  quality: number;
}

export const usePrint = (mapViewRef: any) => {
  // Dialog state
  const printDialogVisible = ref(false);
  // Print options
  const printOptions = reactive<PrintOptions>({
    format: 'png',
    width: 800,
    height: 600,
    showScale: true,
    showLegend: false,
    showTitle: true,
    title: '地图导出',
    orientation: 'landscape',
    paperSize: 'a4',
    dpi: 96,
    quality: 0.8
  });
  // Export format and paper size options
  const exportFormats = [
    { label: 'PNG (图像)', value: 'png' },
    { label: 'JPG (图像)', value: 'jpg' },
    { label: '打印预览', value: 'pdf' }
  ];
  const paperSizes = [
    { label: 'A3', value: 'a3', width: 297, height: 420 },
    { label: 'A4', value: 'a4', width: 210, height: 297 },
    { label: 'A5', value: 'a5', width: 148, height: 210 },
    { label: '自定义', value: 'custom' }
  ];

  // Update dimensions based on paper size/orientation
  const updateDimensions = () => {
    if (printOptions.paperSize !== 'custom') {
      const selectedPaper = paperSizes.find(p => p.value === printOptions.paperSize);
      if (selectedPaper) {
        if (printOptions.orientation === 'landscape') {
          printOptions.width = selectedPaper.height * (printOptions.dpi / 25.4);
          printOptions.height = selectedPaper.width * (printOptions.dpi / 25.4);
        } else {
          printOptions.width = selectedPaper.width * (printOptions.dpi / 25.4);
          printOptions.height = selectedPaper.height * (printOptions.dpi / 25.4);
        }
      }
    }
  };

  watch([
    () => printOptions.paperSize,
    () => printOptions.orientation,
    () => printOptions.dpi
  ], updateDimensions);

  // Open dialog
  const openPrintDialog = () => {
    printOptions.title = `地图导出 - ${new Date().toLocaleString()}`;
    updateDimensions();
    printDialogVisible.value = true;
  };

  // Print logic (screenshot and export)
  const executePrint = async () => {
    console.log('[Print] executePrint called', { mapViewRef: mapViewRef.value, printOptions: { ...printOptions } });
    if (!mapViewRef.value) {
      alert('地图未加载完成，无法导出');
      return;
    };
    try {
      // Always use the raw MapView instance, never a Proxy
      const rawMapView = toRaw(mapViewRef.value);
      console.log('[Print] rawMapView type:', Object.prototype.toString.call(rawMapView));
      // Deep clone to guarantee no Proxy/Ref in options
      const rawOptions = toRaw(printOptions);
      const screenshotOptions = JSON.parse(JSON.stringify(rawOptions));
      screenshotOptions.format = typeof screenshotOptions.format === 'string' ? (screenshotOptions.format === 'pdf' ? 'png' : screenshotOptions.format) : 'png';
      screenshotOptions.width = Number(screenshotOptions.width);
      screenshotOptions.height = Number(screenshotOptions.height);
      screenshotOptions.quality = Number(screenshotOptions.quality);
      console.log('[Print] screenshotOptions:', screenshotOptions, 'types:', {
        format: typeof screenshotOptions.format,
        width: typeof screenshotOptions.width,
        height: typeof screenshotOptions.height,
        quality: typeof screenshotOptions.quality
      });
      const screenshot = await rawMapView.takeScreenshot(screenshotOptions);
      if (!screenshot || !screenshot.dataUrl) {
        alert('截图失败，未获得图像数据');
        return;
      }
      // Overlay title and scale on the image if needed
      let finalDataUrl = screenshot.dataUrl;
      if (printOptions.showTitle || printOptions.showScale) {
        finalDataUrl = await addOverlayToImage(screenshot.dataUrl, printOptions, rawMapView);
      }
      if (screenshotOptions.format === 'png' || screenshotOptions.format === 'jpg') {
        const link = document.createElement('a');
        link.download = `map-export-${Date.now()}.${screenshotOptions.format}`;
        link.href = finalDataUrl;
        link.click();
      } else if (rawOptions.format === 'pdf') {
        createPrintPreview(finalDataUrl);
      } else {
        alert('不支持的导出格式');
      }
    } catch (err: any) {
      console.error('[Print] 导出失败:', err);
      alert('导出失败: ' + (err.message || err));
    } finally {
      printDialogVisible.value = false;
    }

// Helper: Overlay title and scale on the exported image
async function addOverlayToImage(imageUrl: string, options: PrintOptions, mapView: any): Promise<string> {
  return new Promise((resolve, reject) => {
    const img = new window.Image();
    img.crossOrigin = 'anonymous';
    img.onload = () => {
      const canvas = document.createElement('canvas');
      canvas.width = img.width;
      canvas.height = img.height;
      const ctx = canvas.getContext('2d');
      if (!ctx) return resolve(imageUrl);
      ctx.drawImage(img, 0, 0);
      // Title
      if (options.showTitle && options.title) {
        ctx.font = 'bold 28px Arial';
        ctx.fillStyle = 'rgba(0,0,0,0.7)';
        ctx.fillRect(0, 0, canvas.width, 48);
        ctx.fillStyle = '#fff';
        ctx.textAlign = 'center';
        ctx.fillText(options.title, canvas.width / 2, 34);
      }
      // Scale
      if (options.showScale && mapView && mapView.scale) {
        ctx.font = 'bold 18px Arial';
        ctx.fillStyle = 'rgba(0,0,0,0.7)';
        ctx.fillRect(0, canvas.height - 38, 260, 38);
        ctx.fillStyle = '#fff';
        ctx.textAlign = 'left';
        ctx.fillText(`比例尺: 1:${Math.round(mapView.scale)}`, 18, canvas.height - 14);
      }
      resolve(canvas.toDataURL());
    };
    img.onerror = () => resolve(imageUrl);
    img.src = imageUrl;
  });
}
    printDialogVisible.value = false;
  };

  // Print preview window
  const createPrintPreview = (imageDataUrl: string) => {
    const printWindow = window.open('', '_blank', 'width=800,height=600');
    if (!printWindow) return;
    const mapScale = mapViewRef.value?.scale ? Math.round(mapViewRef.value.scale).toLocaleString() : 'N/A';
    let paperWidth = 210;
    let paperHeight = 297;
    if (printOptions.paperSize !== 'custom') {
      const selectedPaper = paperSizes.find(p => p.value === printOptions.paperSize);
      if (selectedPaper) {
        if (printOptions.orientation === 'landscape') {
          paperWidth = selectedPaper.height;
          paperHeight = selectedPaper.width;
        } else {
          paperWidth = selectedPaper.width;
          paperHeight = selectedPaper.height;
        }
      }
    } else {
      paperWidth = printOptions.width / (printOptions.dpi / 25.4);
      paperHeight = printOptions.height / (printOptions.dpi / 25.4);
    }
    let htmlContent = `<!DOCTYPE html><html><head><title>${printOptions.title}</title><style>@media print {@page {size: ${printOptions.orientation === 'landscape' ? 'landscape' : 'portrait'};margin: 10mm;}body {margin: 0;padding: 0;}}body {font-family: Arial, sans-serif;display: flex;flex-direction: column;align-items: center;padding: 20px;}.title {font-size: 18px;font-weight: bold;margin-bottom: 15px;text-align: center;}.map-container {width: ${paperWidth * 0.9}mm;position: relative;}.map-image {width: 100%;height: auto;box-shadow: 0 1px 3px rgba(0, 0, 0, 0.2);}.map-info {display: flex;justify-content: space-between;font-size: 10px;margin-top: 5px;width: 100%;}.print-button {margin: 20px 0;padding: 8px 16px;background: #1976d2;color: white;border: none;border-radius: 4px;cursor: pointer;}</style></head><body>`;
    if (printOptions.showTitle) {
      htmlContent += `<div class="title">${printOptions.title}</div>`;
    }
    htmlContent += `<div class="map-container"><img src="${imageDataUrl}" class="map-image" />`;
    htmlContent += `<div class="map-info">`;
    if (printOptions.showScale) {
      htmlContent += `<div>比例尺: 1:${mapScale}</div>`;
    }
    htmlContent += `<div>${new Date().toLocaleString()}</div>`;
    htmlContent += `</div></div>`;
    htmlContent += `<button class="print-button" onclick="window.print(); return false;">打印地图</button><button class="print-button" onclick="window.close(); return false;">关闭</button><script>window.onload = function() {}</script>`;
    htmlContent += '<' + '/body>' + '<' + '/html>';
    printWindow.document.open();
    printWindow.document.write(htmlContent);
    printWindow.document.close();
  };

  return {
    printDialogVisible,
    printOptions,
    exportFormats,
    paperSizes,
    openPrintDialog,
    executePrint
  };
};
