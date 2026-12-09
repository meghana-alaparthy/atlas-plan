import type { Conflict, PlanProposal, Suggestion } from '../api'

function conflictLabel(kind: Conflict['kind']): string {
  switch (kind) {
    case 'OVER_CAPACITY':
      return 'Over capacity'
    case 'MISSED_DEADLINE':
      return 'Missed deadline'
    case 'DEPENDENCY':
      return 'Dependency'
    case 'UNASSIGNED':
      return 'Unassigned'
  }
}

export function PlanTable({ plan }: { plan: PlanProposal }) {
  const weeks = Array.from({ length: plan.horizonWeeks }, (_, i) => i + 1)
  return (
    <section className="card">
      <h2>Proposed schedule</h2>
      {plan.schedule.length === 0 ? (
        <p className="muted">Nothing scheduled yet.</p>
      ) : (
        <table>
          <thead>
            <tr>
              <th>Task</th>
              <th>Assignee</th>
              <th>Weeks</th>
              <th>Effort</th>
              <th>Priority</th>
              <th>Status</th>
            </tr>
          </thead>
          <tbody>
            {plan.schedule.map((row) => (
              <tr key={row.taskId}>
                <td>{row.title}</td>
                <td>{row.assignee ?? 'Unassigned'}</td>
                <td>
                  {row.startWeek === 0
                    ? 'Done'
                    : `Week ${row.startWeek}${row.endWeek > row.startWeek ? ` – ${row.endWeek}` : ''}`}
                </td>
                <td>{row.estimateHours}h</td>
                <td>
                  <span className={`pill pill-${row.priority.toLowerCase()}`}>{row.priority}</span>
                </td>
                <td>{row.status}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
      <p className="muted">Planning horizon: {plan.horizonWeeks} weeks (weeks {weeks.join(', ')}).</p>
    </section>
  )
}

export function ConflictsPanel({ conflicts }: { conflicts: Conflict[] }) {
  return (
    <section className="card">
      <h2>Conflicts ({conflicts.length})</h2>
      {conflicts.length === 0 ? (
        <p className="ok">No conflicts — the plan fits capacity and deadlines.</p>
      ) : (
        <ul className="list">
          {conflicts.map((c, i) => (
            <li key={i} className="conflict">
              <strong>{conflictLabel(c.kind)}:</strong> {c.title}
              <span className="muted"> — {c.detail}</span>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}

export function SuggestionsPanel({ suggestions }: { suggestions: Suggestion[] }) {
  return (
    <section className="card">
      <h2>Suggestions</h2>
      {suggestions.length === 0 ? (
        <p className="muted">Nothing to suggest — the plan looks good as it is.</p>
      ) : (
        <ul className="list">
          {suggestions.map((s, i) => (
            <li key={i} className="suggestion">
              <strong>{s.action}</strong> — {s.taskTitle}
              <span className="muted"> — {s.reason}</span>
              <span className="score">score {s.score}</span>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
