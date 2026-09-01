/**
 * ECharts 主题配置
 * 基于 design-tokens.css 定义的变量
 */

import type { EChartsOption } from 'echarts'

// 浅色模式主题
export const lightTheme: any = {
  color: [
    '#10b981', // --chart-series-1
    '#3b82f6', // --chart-series-2
    '#f59e0b', // --chart-series-3
    '#8b5cf6', // --chart-series-4
    '#ec4899', // --chart-series-5
    '#06b6d4', // --chart-series-6
    '#84cc16', // --chart-series-7
    '#f97316'  // --chart-series-8
  ],
  backgroundColor: 'transparent',
  textStyle: {
    color: '#475569' // --app-text-secondary
  },
  title: {
    textStyle: {
      color: '#0f172a', // --app-text
      fontWeight: 600
    },
    subtextStyle: {
      color: '#64748b' // --app-text-muted
    }
  },
  line: {
    itemStyle: {
      borderWidth: 2
    },
    lineStyle: {
      width: 2
    },
    symbolSize: 6,
    symbol: 'circle',
    smooth: false
  },
  radar: {
    itemStyle: {
      borderWidth: 2
    },
    lineStyle: {
      width: 2
    },
    symbolSize: 6,
    symbol: 'circle',
    smooth: false
  },
  bar: {
    itemStyle: {
      barBorderWidth: 0,
      barBorderColor: '#e2e8f0'
    }
  },
  pie: {
    itemStyle: {
      borderWidth: 0,
      borderColor: '#e2e8f0'
    }
  },
  scatter: {
    itemStyle: {
      borderWidth: 0,
      borderColor: '#e2e8f0'
    }
  },
  boxplot: {
    itemStyle: {
      borderWidth: 0,
      borderColor: '#e2e8f0'
    }
  },
  parallel: {
    itemStyle: {
      borderWidth: 0,
      borderColor: '#e2e8f0'
    }
  },
  sankey: {
    itemStyle: {
      borderWidth: 0,
      borderColor: '#e2e8f0'
    }
  },
  funnel: {
    itemStyle: {
      borderWidth: 0,
      borderColor: '#e2e8f0'
    }
  },
  gauge: {
    itemStyle: {
      borderWidth: 0,
      borderColor: '#e2e8f0'
    }
  },
  candlestick: {
    itemStyle: {
      color: '#10b981',
      color0: '#ef4444',
      borderColor: '#10b981',
      borderColor0: '#ef4444',
      borderWidth: 1
    }
  },
  graph: {
    itemStyle: {
      borderWidth: 0,
      borderColor: '#e2e8f0'
    },
    lineStyle: {
      width: 1,
      color: '#94a3b8'
    },
    symbolSize: 6,
    symbol: 'circle',
    smooth: false,
    color: [
      '#10b981',
      '#3b82f6',
      '#f59e0b',
      '#8b5cf6',
      '#ec4899',
      '#06b6d4',
      '#84cc16',
      '#f97316'
    ],
    label: {
      color: '#0f172a'
    }
  },
  map: {
    itemStyle: {
      areaColor: '#f1f5f9',
      borderColor: '#cbd5e1',
      borderWidth: 0.5
    },
    label: {
      color: '#0f172a'
    },
    emphasis: {
      itemStyle: {
        areaColor: '#10b981',
        borderColor: '#059669',
        borderWidth: 1
      },
      label: {
        color: '#ffffff'
      }
    }
  },
  geo: {
    itemStyle: {
      areaColor: '#f1f5f9',
      borderColor: '#cbd5e1',
      borderWidth: 0.5
    },
    label: {
      color: '#0f172a'
    },
    emphasis: {
      itemStyle: {
        areaColor: '#10b981',
        borderColor: '#059669',
        borderWidth: 1
      },
      label: {
        color: '#ffffff'
      }
    }
  },
  categoryAxis: {
    axisLine: {
      show: true,
      lineStyle: {
        color: '#e2e8f0' // --chart-grid
      }
    },
    axisTick: {
      show: true,
      lineStyle: {
        color: '#e2e8f0'
      }
    },
    axisLabel: {
      show: true,
      color: '#94a3b8' // --chart-axis
    },
    splitLine: {
      show: false,
      lineStyle: {
        color: ['#f1f5f9']
      }
    },
    splitArea: {
      show: false,
      areaStyle: {
        color: ['rgba(250,250,250,0.3)', 'rgba(200,200,200,0.3)']
      }
    }
  },
  valueAxis: {
    axisLine: {
      show: false,
      lineStyle: {
        color: '#e2e8f0'
      }
    },
    axisTick: {
      show: false,
      lineStyle: {
        color: '#e2e8f0'
      }
    },
    axisLabel: {
      show: true,
      color: '#94a3b8'
    },
    splitLine: {
      show: true,
      lineStyle: {
        color: ['#e2e8f0']
      }
    },
    splitArea: {
      show: false,
      areaStyle: {
        color: ['rgba(250,250,250,0.3)', 'rgba(200,200,200,0.3)']
      }
    }
  },
  logAxis: {
    axisLine: {
      show: false,
      lineStyle: {
        color: '#e2e8f0'
      }
    },
    axisTick: {
      show: false,
      lineStyle: {
        color: '#e2e8f0'
      }
    },
    axisLabel: {
      show: true,
      color: '#94a3b8'
    },
    splitLine: {
      show: true,
      lineStyle: {
        color: ['#e2e8f0']
      }
    },
    splitArea: {
      show: false,
      areaStyle: {
        color: ['rgba(250,250,250,0.3)', 'rgba(200,200,200,0.3)']
      }
    }
  },
  timeAxis: {
    axisLine: {
      show: true,
      lineStyle: {
        color: '#e2e8f0'
      }
    },
    axisTick: {
      show: true,
      lineStyle: {
        color: '#e2e8f0'
      }
    },
    axisLabel: {
      show: true,
      color: '#94a3b8'
    },
    splitLine: {
      show: false,
      lineStyle: {
        color: ['#f1f5f9']
      }
    },
    splitArea: {
      show: false,
      areaStyle: {
        color: ['rgba(250,250,250,0.3)', 'rgba(200,200,200,0.3)']
      }
    }
  },
  toolbox: {
    iconStyle: {
      borderColor: '#94a3b8'
    },
    emphasis: {
      iconStyle: {
        borderColor: '#10b981'
      }
    }
  },
  legend: {
    textStyle: {
      color: '#475569' // --chart-legend-text
    }
  },
  tooltip: {
    backgroundColor: 'rgba(255, 255, 255, 0.95)', // --chart-tooltip-bg
    borderColor: '#e2e8f0', // --chart-tooltip-border
    borderWidth: 1,
    textStyle: {
      color: '#0f172a' // --chart-tooltip-text
    },
    axisPointer: {
      lineStyle: {
        color: '#94a3b8',
        width: 1
      },
      crossStyle: {
        color: '#94a3b8',
        width: 1
      }
    }
  },
  timeline: {
    lineStyle: {
      color: '#94a3b8',
      width: 1
    },
    itemStyle: {
      color: '#10b981',
      borderWidth: 1
    },
    controlStyle: {
      color: '#10b981',
      borderColor: '#10b981',
      borderWidth: 0.5
    },
    checkpointStyle: {
      color: '#10b981',
      borderColor: '#059669'
    },
    label: {
      color: '#475569'
    },
    emphasis: {
      itemStyle: {
        color: '#10b981'
      },
      controlStyle: {
        color: '#10b981',
        borderColor: '#10b981',
        borderWidth: 0.5
      },
      label: {
        color: '#475569'
      }
    }
  },
  visualMap: {
    color: ['#10b981', '#34d399', '#6ee7b7']
  },
  dataZoom: {
    backgroundColor: 'rgba(255,255,255,0)',
    dataBackgroundColor: 'rgba(16,185,129,0.3)',
    fillerColor: 'rgba(16,185,129,0.2)',
    handleColor: '#10b981',
    handleSize: '100%',
    textStyle: {
      color: '#475569'
    }
  },
  markPoint: {
    label: {
      color: '#0f172a'
    },
    emphasis: {
      label: {
        color: '#0f172a'
      }
    }
  }
}

// 深色模式主题
export const darkTheme: any = {
  color: [
    '#10b981',
    '#3b82f6',
    '#f59e0b',
    '#8b5cf6',
    '#ec4899',
    '#06b6d4',
    '#84cc16',
    '#f97316'
  ],
  backgroundColor: 'transparent',
  textStyle: {
    color: '#cbd5e1'
  },
  title: {
    textStyle: {
      color: '#f1f5f9',
      fontWeight: 600
    },
    subtextStyle: {
      color: '#94a3b8'
    }
  },
  line: {
    itemStyle: {
      borderWidth: 2
    },
    lineStyle: {
      width: 2
    },
    symbolSize: 6,
    symbol: 'circle',
    smooth: false
  },
  radar: {
    itemStyle: {
      borderWidth: 2
    },
    lineStyle: {
      width: 2
    },
    symbolSize: 6,
    symbol: 'circle',
    smooth: false
  },
  bar: {
    itemStyle: {
      barBorderWidth: 0,
      barBorderColor: '#334155'
    }
  },
  pie: {
    itemStyle: {
      borderWidth: 0,
      borderColor: '#334155'
    }
  },
  scatter: {
    itemStyle: {
      borderWidth: 0,
      borderColor: '#334155'
    }
  },
  boxplot: {
    itemStyle: {
      borderWidth: 0,
      borderColor: '#334155'
    }
  },
  parallel: {
    itemStyle: {
      borderWidth: 0,
      borderColor: '#334155'
    }
  },
  sankey: {
    itemStyle: {
      borderWidth: 0,
      borderColor: '#334155'
    }
  },
  funnel: {
    itemStyle: {
      borderWidth: 0,
      borderColor: '#334155'
    }
  },
  gauge: {
    itemStyle: {
      borderWidth: 0,
      borderColor: '#334155'
    }
  },
  candlestick: {
    itemStyle: {
      color: '#10b981',
      color0: '#ef4444',
      borderColor: '#10b981',
      borderColor0: '#ef4444',
      borderWidth: 1
    }
  },
  graph: {
    itemStyle: {
      borderWidth: 0,
      borderColor: '#334155'
    },
    lineStyle: {
      width: 1,
      color: '#64748b'
    },
    symbolSize: 6,
    symbol: 'circle',
    smooth: false,
    color: [
      '#10b981',
      '#3b82f6',
      '#f59e0b',
      '#8b5cf6',
      '#ec4899',
      '#06b6d4',
      '#84cc16',
      '#f97316'
    ],
    label: {
      color: '#f1f5f9'
    }
  },
  map: {
    itemStyle: {
      areaColor: '#1e293b',
      borderColor: '#475569',
      borderWidth: 0.5
    },
    label: {
      color: '#f1f5f9'
    },
    emphasis: {
      itemStyle: {
        areaColor: '#10b981',
        borderColor: '#059669',
        borderWidth: 1
      },
      label: {
        color: '#ffffff'
      }
    }
  },
  geo: {
    itemStyle: {
      areaColor: '#1e293b',
      borderColor: '#475569',
      borderWidth: 0.5
    },
    label: {
      color: '#f1f5f9'
    },
    emphasis: {
      itemStyle: {
        areaColor: '#10b981',
        borderColor: '#059669',
        borderWidth: 1
      },
      label: {
        color: '#ffffff'
      }
    }
  },
  categoryAxis: {
    axisLine: {
      show: true,
      lineStyle: {
        color: '#334155'
      }
    },
    axisTick: {
      show: true,
      lineStyle: {
        color: '#334155'
      }
    },
    axisLabel: {
      show: true,
      color: '#64748b'
    },
    splitLine: {
      show: false,
      lineStyle: {
        color: ['#334155']
      }
    },
    splitArea: {
      show: false,
      areaStyle: {
        color: ['rgba(250,250,250,0.05)', 'rgba(200,200,200,0.02)']
      }
    }
  },
  valueAxis: {
    axisLine: {
      show: false,
      lineStyle: {
        color: '#334155'
      }
    },
    axisTick: {
      show: false,
      lineStyle: {
        color: '#334155'
      }
    },
    axisLabel: {
      show: true,
      color: '#64748b'
    },
    splitLine: {
      show: true,
      lineStyle: {
        color: ['#334155']
      }
    },
    splitArea: {
      show: false,
      areaStyle: {
        color: ['rgba(250,250,250,0.05)', 'rgba(200,200,200,0.02)']
      }
    }
  },
  logAxis: {
    axisLine: {
      show: false,
      lineStyle: {
        color: '#334155'
      }
    },
    axisTick: {
      show: false,
      lineStyle: {
        color: '#334155'
      }
    },
    axisLabel: {
      show: true,
      color: '#64748b'
    },
    splitLine: {
      show: true,
      lineStyle: {
        color: ['#334155']
      }
    },
    splitArea: {
      show: false,
      areaStyle: {
        color: ['rgba(250,250,250,0.05)', 'rgba(200,200,200,0.02)']
      }
    }
  },
  timeAxis: {
    axisLine: {
      show: true,
      lineStyle: {
        color: '#334155'
      }
    },
    axisTick: {
      show: true,
      lineStyle: {
        color: '#334155'
      }
    },
    axisLabel: {
      show: true,
      color: '#64748b'
    },
    splitLine: {
      show: false,
      lineStyle: {
        color: ['#334155']
      }
    },
    splitArea: {
      show: false,
      areaStyle: {
        color: ['rgba(250,250,250,0.05)', 'rgba(200,200,200,0.02)']
      }
    }
  },
  toolbox: {
    iconStyle: {
      borderColor: '#64748b'
    },
    emphasis: {
      iconStyle: {
        borderColor: '#10b981'
      }
    }
  },
  legend: {
    textStyle: {
      color: '#cbd5e1'
    }
  },
  tooltip: {
    backgroundColor: 'rgba(30, 41, 59, 0.95)',
    borderColor: '#475569',
    borderWidth: 1,
    textStyle: {
      color: '#f1f5f9'
    },
    axisPointer: {
      lineStyle: {
        color: '#64748b',
        width: 1
      },
      crossStyle: {
        color: '#64748b',
        width: 1
      }
    }
  },
  timeline: {
    lineStyle: {
      color: '#64748b',
      width: 1
    },
    itemStyle: {
      color: '#10b981',
      borderWidth: 1
    },
    controlStyle: {
      color: '#10b981',
      borderColor: '#10b981',
      borderWidth: 0.5
    },
    checkpointStyle: {
      color: '#10b981',
      borderColor: '#059669'
    },
    label: {
      color: '#cbd5e1'
    },
    emphasis: {
      itemStyle: {
        color: '#10b981'
      },
      controlStyle: {
        color: '#10b981',
        borderColor: '#10b981',
        borderWidth: 0.5
      },
      label: {
        color: '#cbd5e1'
      }
    }
  },
  visualMap: {
    color: ['#10b981', '#34d399', '#6ee7b7']
  },
  dataZoom: {
    backgroundColor: 'rgba(255,255,255,0)',
    dataBackgroundColor: 'rgba(16,185,129,0.2)',
    fillerColor: 'rgba(16,185,129,0.15)',
    handleColor: '#10b981',
    handleSize: '100%',
    textStyle: {
      color: '#cbd5e1'
    }
  },
  markPoint: {
    label: {
      color: '#f1f5f9'
    },
    emphasis: {
      label: {
        color: '#f1f5f9'
      }
    }
  }
}

// 根据主题模式获取对应配置
export function getEChartsTheme(isDark: boolean): EChartsOption {
  return isDark ? darkTheme : lightTheme
}
