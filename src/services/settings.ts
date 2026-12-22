const SERVER_ANALYSIS_KEY = 'serverAnalysisEnabled'

// El análisis en servidor está apagado hasta que el usuario lo active.
export async function loadServerAnalysisEnabled(): Promise<boolean> {
  const stored = await chrome.storage.local.get(SERVER_ANALYSIS_KEY)
  return stored[SERVER_ANALYSIS_KEY] === true
}

export async function saveServerAnalysisEnabled(enabled: boolean) {
  await chrome.storage.local.set({ [SERVER_ANALYSIS_KEY]: enabled })
}
