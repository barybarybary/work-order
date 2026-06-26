import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

export const useThemeStore = defineStore('theme', () => {
  const themes = [
    {
      id: 'blue',
      name: '蓝色主题',
      primary: '#3b82f6',
      secondary: '#8b5cf6',
      accent: '#ec4899',
      bgGradient: 'linear-gradient(135deg, #0f172a 0%, #1e293b 50%, #0f172a 100%)',
      sidebarBg: 'linear-gradient(180deg, #1a1a2e 0%, #16213e 100%)'
    },
    {
      id: 'green',
      name: '绿色主题',
      primary: '#059669',
      secondary: '#10b981',
      accent: '#84cc16',
      bgGradient: 'linear-gradient(135deg, #064e3b 0%, #166534 50%, #064e3b 100%)',
      sidebarBg: 'linear-gradient(180deg, #022c22 0%, #064e3b 100%)'
    },
    {
      id: 'purple',
      name: '紫色主题',
      primary: '#7c3aed',
      secondary: '#a855f7',
      accent: '#ec4899',
      bgGradient: 'linear-gradient(135deg, #1e1b4b 0%, #312e81 50%, #1e1b4b 100%)',
      sidebarBg: 'linear-gradient(180deg, #1e1b4b 0%, #312e81 100%)'
    },
    {
      id: 'orange',
      name: '橙色主题',
      primary: '#ea580c',
      secondary: '#fb923c',
      accent: '#fbbf24',
      bgGradient: 'linear-gradient(135deg, #431407 0%, #7c2d12 50%, #431407 100%)',
      sidebarBg: 'linear-gradient(180deg, #431407 0%, #7c2d12 100%)'
    },
    {
      id: 'red',
      name: '红色主题',
      primary: '#dc2626',
      secondary: '#ef4444',
      accent: '#f43f5e',
      bgGradient: 'linear-gradient(135deg, #450a0a 0%, #7f1d1d 50%, #450a0a 100%)',
      sidebarBg: 'linear-gradient(180deg, #450a0a 0%, #7f1d1d 100%)'
    },
    {
      id: 'cyan',
      name: '青色主题',
      primary: '#0891b2',
      secondary: '#22d3ee',
      accent: '#14b8a6',
      bgGradient: 'linear-gradient(135deg, #0c4a6e 0%, #075985 50%, #0c4a6e 100%)',
      sidebarBg: 'linear-gradient(180deg, #0c4a6e 0%, #075985 100%)'
    }
  ]

  const currentThemeId = ref(localStorage.getItem('theme') || 'blue')

  const currentTheme = computed(() => {
    return themes.find(t => t.id === currentThemeId.value) || themes[0]
  })

  function setTheme(themeId) {
    const theme = themes.find(t => t.id === themeId)
    if (theme) {
      currentThemeId.value = themeId
      localStorage.setItem('theme', themeId)
      applyTheme(theme)
    }
  }

  function applyTheme(theme) {
    const root = document.documentElement
    root.style.setProperty('--theme-primary', theme.primary)
    root.style.setProperty('--theme-secondary', theme.secondary)
    root.style.setProperty('--theme-accent', theme.accent)
    root.style.setProperty('--theme-bg-gradient', theme.bgGradient)
    root.style.setProperty('--theme-sidebar-bg', theme.sidebarBg)
  }

  function initTheme() {
    applyTheme(currentTheme.value)
  }

  return {
    themes,
    currentThemeId,
    currentTheme,
    setTheme,
    initTheme
  }
})