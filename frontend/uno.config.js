// UnoCSS 配置。页面主样式用原子类写，不再靠一大段手写全局 CSS。
import { defineConfig, presetUno } from 'unocss'

export default defineConfig({
  // presetUno 提供常用原子类，例如 flex、px-4、rounded-2xl、text-[#6e6e73]。
  presets: [presetUno()],
  theme: {
    colors: {
      // 苹果风格用色：浅灰底、近黑正文、次要灰、细分隔线、克制的系统蓝。
      canvas: '#f5f5f7',
      ink: '#1d1d1f',
      mute: '#6e6e73',
      line: '#d2d2d7',
      brand: '#0071e3',
      danger: '#d70015',
    },
    fontFamily: {
      // SF 风格系统字体栈。Windows 上会落到 Segoe UI / 微软雅黑。
      sans: '-apple-system, BlinkMacSystemFont, "SF Pro Text", "SF Pro Display", "Segoe UI", "PingFang SC", "Hiragino Sans GB", "Microsoft YaHei", sans-serif',
    },
    // 顶栏半透明时用到的细线颜色，接近 apple.com 导航底边。
    borderColor: {
      hairline: 'rgba(0, 0, 0, 0.08)',
    },
  },
})
