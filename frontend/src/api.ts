export interface Project {
  id: number
  name: string
  description: string
  status: string
}

export interface TaskItem {
  id: number
  projectId: number
  title: string
  description: string
  priority: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL'
  estimateHours: number
  dueWeek: number
  assignee: string | null
  status: 'TODO' | 'IN_PROGRESS' | 'DONE'
  dependsOnIds: number[]
}

export interface ScheduledTask {
  taskId: number
  title: string
  assignee: string | null
  startWeek: number
  endWeek: number
  estimateHours: number
  priority: string
  status: string
}

export interface Conflict {
  kind: 'OVER_CAPACITY' | 'MISSED_DEADLINE' | 'DEPENDENCY' | 'UNASSIGNED'
  taskId: number
  title: string
  detail: string
}

export interface Suggestion {
  taskTitle: string
  action: string
  reason: string
  score: number
}

export interface PlanProposal {
  projectId: number
  horizonWeeks: number
  schedule: ScheduledTask[]
  conflicts: Conflict[]
  suggestions: Suggestion[]
}

export interface PlanEvent {
  topic: string
  type: string
  projectId: number | null
  taskId: number | null
  message: string
  occurredAt: string
}

const API = '/api'

async function get<T>(path: string): Promise<T> {
  const res = await fetch(`${API}${path}`)
  if (!res.ok) throw new Error(`Request failed: ${res.status}`)
  return res.json() as Promise<T>
}

export const api = {
  projects: () => get<Project[]>('/projects'),
  tasks: (projectId: number) => get<TaskItem[]>(`/projects/${projectId}/tasks`),
  plan: (projectId: number) => get<PlanProposal>(`/projects/${projectId}/plan`),
  events: () => get<PlanEvent[]>('/events'),
  updateTask: async (taskId: number, changes: Partial<TaskItem>): Promise<TaskItem> => {
    const res = await fetch(`${API}/tasks/${taskId}`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(changes),
    })
    if (!res.ok) throw new Error(`Update failed: ${res.status}`)
    return res.json() as Promise<TaskItem>
  },
}
