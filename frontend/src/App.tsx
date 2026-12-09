import { useEffect, useState } from 'react'
import { api, type PlanEvent, type PlanProposal, type Project, type TaskItem } from './api'
import { ConflictsPanel, PlanTable, SuggestionsPanel } from './components/Panels'

export default function App() {
  const [projects, setProjects] = useState<Project[]>([])
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const [tasks, setTasks] = useState<TaskItem[]>([])
  const [plan, setPlan] = useState<PlanProposal | null>(null)
  const [events, setEvents] = useState<PlanEvent[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    api
      .projects()
      .then((list) => {
        setProjects(list)
        if (list.length > 0) setSelectedId(list[0].id)
      })
      .catch(() => setError('Could not reach the backend. Start it with ./run-backend.sh and reload.'))
      .finally(() => setLoading(false))
  }, [])

  useEffect(() => {
    if (selectedId === null) return
    setPlan(null)
    Promise.all([api.tasks(selectedId), api.plan(selectedId), api.events()])
      .then(([taskList, proposal, eventList]) => {
        setTasks(taskList)
        setPlan(proposal)
        setEvents(eventList)
      })
      .catch(() => setError('Could not load the plan for this project.'))
  }, [selectedId])

  async function markDone(task: TaskItem) {
    try {
      await api.updateTask(task.id, { status: 'DONE' })
      const [taskList, proposal, eventList] = await Promise.all([
        api.tasks(selectedId!),
        api.plan(selectedId!),
        api.events(),
      ])
      setTasks(taskList)
      setPlan(proposal)
      setEvents(eventList)
    } catch {
      setError('Could not update that task.')
    }
  }

  const selected = projects.find((p) => p.id === selectedId)

  return (
    <div className="app">
      <header>
        <h1>AtlasPlan</h1>
        <p className="subtitle">Intelligent planning optimizer — balance priority, dependencies, and capacity.</p>
      </header>

      {loading && <p>Loading projects…</p>}
      {error && <p className="error">{error}</p>}

      {!loading && !error && (
        <>
          <nav className="project-tabs">
            {projects.map((p) => (
              <button
                key={p.id}
                className={p.id === selectedId ? 'tab active' : 'tab'}
                onClick={() => setSelectedId(p.id)}
              >
                {p.name}
              </button>
            ))}
          </nav>

          {selected && (
            <p className="muted">
              {selected.description} · Status: {selected.status}
            </p>
          )}

          <div className="grid">
            <main>
              {plan ? (
                <PlanTable plan={plan} />
              ) : (
                <p>Building the optimized plan…</p>
              )}
              {plan && <ConflictsPanel conflicts={plan.conflicts} />}
              {plan && <SuggestionsPanel suggestions={plan.suggestions} />}
            </main>

            <aside>
              <section className="card">
                <h2>Tasks ({tasks.length})</h2>
                <ul className="list">
                  {tasks.map((t) => (
                    <li key={t.id} className="task-row">
                      <div>
                        <strong>{t.title}</strong>
                        <span className="muted">
                          {' '}
                          — {t.estimateHours}h · due week {t.dueWeek} · {t.assignee ?? 'unassigned'}
                        </span>
                      </div>
                      {t.status !== 'DONE' && (
                        <button className="small" onClick={() => markDone(t)}>
                          Mark done
                        </button>
                      )}
                    </li>
                  ))}
                </ul>
              </section>

              <section className="card">
                <h2>Recent plan events</h2>
                {events.length === 0 ? (
                  <p className="muted">No events yet.</p>
                ) : (
                  <ul className="list">
                    {events.slice(0, 8).map((e, i) => (
                      <li key={i} className="event-row">
                        <span className="muted">{new Date(e.occurredAt).toLocaleTimeString()}</span>{' '}
                        {e.message}
                      </li>
                    ))}
                  </ul>
                )}
              </section>
            </aside>
          </div>
        </>
      )}
    </div>
  )
}
