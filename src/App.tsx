import { useEffect, useState } from 'react'
import { RiskReport } from './components/RiskReport'
import { ServerToggle, type ServerStatus } from './components/ServerToggle'
import { collectPageFacts } from './content/collect-page-facts'
import { analyzePage, type PageFacts } from './core/page-analyzer'
import { calculateScore } from './core/score'
import { getRegistrableDomain } from './core/server-signals'
import type { Signal } from './core/types'
import { analyzeUrl } from './core/url-analyzer'
import { fetchServerSignals } from './services/backend-client'
import {
  loadServerAnalysisEnabled,
  saveServerAnalysisEnabled,
} from './services/settings'

interface ServerResult {
  domain: string
  status: 'ok' | 'error'
  signals: Signal[]
}

function App() {
  const [url, setUrl] = useState<string | null>(null)
  const [pageFacts, setPageFacts] = useState<PageFacts | null>(null)
  const [serverEnabled, setServerEnabled] = useState(false)
  const [serverResult, setServerResult] = useState<ServerResult | null>(null)

  const domain = url?.startsWith('http') ? getRegistrableDomain(url) : null

  useEffect(() => {
    async function inspectActiveTab() {
      const [tab] = await chrome.tabs.query({
        active: true,
        currentWindow: true,
      })
      const tabUrl = tab?.url ?? ''

      setUrl(tabUrl)

      if (tab?.id === undefined || !tabUrl.startsWith('http')) {
        return
      }

      try {
        const [injection] = await chrome.scripting.executeScript({
          target: { tabId: tab.id },
          func: collectPageFacts,
        })

        setPageFacts(injection?.result ?? null)
      } catch {
        setPageFacts(null)
      }
    }

    inspectActiveTab()
    loadServerAnalysisEnabled().then(setServerEnabled)
  }, [])

  useEffect(() => {
    if (!serverEnabled || domain === null) {
      return
    }

    // Si el usuario cierra el popup o cambia de opinión antes de la respuesta,
    // el resultado viejo se descarta.
    let cancelled = false

    fetchServerSignals(domain)
      .then((signals) => {
        if (!cancelled) setServerResult({ domain, status: 'ok', signals })
      })
      .catch(() => {
        if (!cancelled)
          setServerResult({ domain, status: 'error', signals: [] })
      })

    return () => {
      cancelled = true
    }
  }, [serverEnabled, domain])

  function handleServerToggle(enabled: boolean) {
    setServerEnabled(enabled)
    saveServerAnalysisEnabled(enabled)
  }

  const currentServerResult =
    serverEnabled && serverResult?.domain === domain ? serverResult : null
  const serverStatus: ServerStatus = !serverEnabled
    ? 'off'
    : (currentServerResult?.status ?? 'loading')

  return (
    <main className="popup">
      <header className="pill popup-header">
        <img src="/icons/icon-32.png" alt="" width={18} height={18} />
        <span>Detector de sitios falsos</span>
      </header>

      {url === null && <p className="glass status">Analizando...</p>}

      {url !== null && !url.startsWith('http') && (
        <p className="glass status">
          Esta página es interna del navegador y no se puede analizar.
        </p>
      )}

      {url !== null && url.startsWith('http') && (
        <RiskReport
          url={url}
          {...getAnalysis(url, pageFacts, currentServerResult?.signals ?? [])}
        />
      )}

      <ServerToggle
        enabled={serverEnabled}
        status={domain === null && serverEnabled ? 'off' : serverStatus}
        onChange={handleServerToggle}
      />
    </main>
  )
}

function getAnalysis(
  url: string,
  pageFacts: PageFacts | null,
  serverSignals: Signal[],
) {
  const signals = [
    ...analyzeUrl(url).signals,
    ...(pageFacts ? analyzePage(pageFacts, url).signals : []),
    ...serverSignals,
  ]

  return { signals, score: calculateScore(signals) }
}

export default App
