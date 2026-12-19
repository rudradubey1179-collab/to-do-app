import { AiGeneratedTask, addDaysIso } from './types'

const MODELS = [
  { id: 'gemini-3-flash-preview', thinkingLevel: 'minimal' },
  { id: 'gemini-3.1-flash-lite', thinkingLevel: null },
  { id: 'gemini-4-hydrogen', thinkingLevel: 'low' }
]

export async function generateWindowsAiPlan(
  apiKey: string,
  goalText: string,
  todayDate: string
): Promise<{ tasks: AiGeneratedTask[]; error?: string }> {
  const cleanKey = apiKey.trim()
  if (!cleanKey) {
    return { tasks: [], error: 'Add Gemini key in Profile' }
  }

  const calendar = Array.from({ length: 7 }, (_, i) => {
    const d = addDaysIso(todayDate, i)
    const dt = new Date(d + 'T00:00:00')
    const dayName = dt.toLocaleDateString('en-US', { weekday: 'long' })
    const label = i === 0 ? 'Today' : i === 1 ? 'Tomorrow' : dayName
    return `${label}=${d} (${dayName})`
  }).join(', ')

  const prompt = `You are a structured productivity and study planner.
Calendar: ${calendar}. Default date: ${todayDate}.
User goal: "${goalText}"
Return ONLY a JSON array of tasks:
[{"title":"...","description":"...","category":"PHYSICS","priority":"HIGH","targetDate":"YYYY-MM-DD","estimatedMinutes":60,"subtasks":["Step 1","Step 2"]}]
category must be one of: ["PHYSICS","CHEMISTRY","MATHEMATICS","MOCK_TEST","REVISION","GENERAL"].
priority must be one of: ["HIGH","MEDIUM","LOW"].`

  for (const m of MODELS) {
    try {
      const genConfig: Record<string, unknown> = {
        temperature: 0.25,
        maxOutputTokens: 4096,
        responseMimeType: 'application/json'
      }
      if (m.thinkingLevel) {
        genConfig.thinkingConfig = { thinkingLevel: m.thinkingLevel }
      }
      const res = await fetch(
        `https://generativelanguage.googleapis.com/v1beta/models/${m.id}:generateContent`,
        {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json',
            'x-goog-api-key': cleanKey
          },
          body: JSON.stringify({
            contents: [{ parts: [{ text: prompt }] }],
            generationConfig: genConfig
          })
        }
      )
      if (!res.ok) continue
      const json = await res.json()
      const rawText = json?.candidates?.[0]?.content?.parts?.[0]?.text
      if (!rawText) continue
      const parsed = parseAiArray(rawText, todayDate)
      if (parsed.length > 0) {
        return { tasks: parsed }
      }
    } catch {
      // try next fast model
    }
  }
  return { tasks: [], error: 'Unable to reach Gemini' }
}

function parseAiArray(rawText: string, defaultDate: string): AiGeneratedTask[] {
  let clean = rawText.trim()
  if (clean.startsWith('```json')) clean = clean.slice(7)
  if (clean.startsWith('```')) clean = clean.slice(3)
  if (clean.endsWith('```')) clean = clean.slice(0, -3)
  clean = clean.trim()

  const start = clean.indexOf('[')
  if (start === -1) return []
  const slice = clean.slice(start)

  let arr: unknown = null
  const end = slice.lastIndexOf(']')
  if (end > 0) {
    try {
      arr = JSON.parse(slice.slice(0, end + 1))
    } catch {
      arr = null
    }
  }
  if (!arr) {
    let searchFrom = slice.length - 1
    while (searchFrom > 0) {
      const objEnd = slice.lastIndexOf('}', searchFrom)
      if (objEnd <= 0) break
      try {
        arr = JSON.parse(slice.slice(0, objEnd + 1) + ']')
        break
      } catch {
        searchFrom = objEnd - 1
      }
    }
  }
  if (!Array.isArray(arr)) return []

  return arr
    .filter((item): item is Record<string, unknown> => Boolean(item && typeof item === 'object'))
    .map((item) => {
      const title = String(item.title || '').trim()
      const rawPrio = String(item.priority || 'MEDIUM').toUpperCase()
      const priority: 'HIGH' | 'MEDIUM' | 'LOW' =
        rawPrio === 'HIGH' ? 'HIGH' : rawPrio === 'LOW' ? 'LOW' : 'MEDIUM'
      const subtasks = Array.isArray(item.subtasks)
        ? item.subtasks.map((s) => String(s).trim()).filter(Boolean)
        : []
      return {
        title,
        description: String(item.description || ''),
        category: String(item.category || 'GENERAL').toUpperCase(),
        priority,
        targetDate: String(item.targetDate || defaultDate),
        estimatedMinutes: Math.max(5, Math.min(360, Number(item.estimatedMinutes || 30))),
        subtasks,
        isSelected: true
      }
    })
    .filter((t) => t.title.length > 0)
}
