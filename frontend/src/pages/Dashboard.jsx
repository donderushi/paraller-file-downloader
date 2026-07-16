import { useEffect, useState } from 'react'
import Layout from '../components/Layout'
import api from '../api/axios'

export default function Dashboard() {
  const [data, setData] = useState(null)

  useEffect(() => {
    const load = async () => {
      try {
        const res = await api.get('/dashboard')
        setData(res.data)
      } catch (e) {
        // silently retry on next interval
      }
    }
    load()
    const interval = setInterval(load, 4000)
    return () => clearInterval(interval)
  }, [])

  if (!data) return <Layout><div className="loading">Loading dashboard…</div></Layout>

  const cards = [
    { label: 'Total downloads', value: data.totalDownloads, icon: '\u25A6', color: 'card-blue' },
    { label: 'Active downloads', value: data.activeDownloads, icon: '\u21E3', color: 'card-orange' },
    { label: 'Completed', value: data.completedDownloads, icon: '\u2713', color: 'card-green' },
  ]

  return (
    <Layout>
      <h2 className="welcome-text">Welcome, {data.userName}</h2>
      <p className="welcome-sub">Here's what's moving through your pipes right now.</p>

      <div className="card-grid">
        {cards.map((c) => (
          <div key={c.label} className={`stat-card glass ${c.color}`}>
            <div className="stat-icon">{c.icon}</div>
            <div>
              <div className="stat-value">{c.value}</div>
              <div className="stat-label">{c.label}</div>
            </div>
          </div>
        ))}
      </div>

      <div className="glass panel">
        <h3>Recent downloads</h3>
        <table className="table">
          <thead>
            <tr><th>File</th><th>Status</th><th>Progress</th></tr>
          </thead>
          <tbody>
            {data.recentDownloads.map((d) => (
              <tr key={d.id}>
                <td>{d.fileName}</td>
                <td><span className={`badge badge-${d.status.toLowerCase()}`}>{d.status}</span></td>
                <td>
                  <div className="progress-bar-track">
                    <div className="progress-bar-fill" style={{ width: `${d.progress}%` }} />
                  </div>
                  <span className="progress-label">{d.progress}%</span>
                </td>
              </tr>
            ))}
            {data.recentDownloads.length === 0 && (
              <tr><td colSpan="3">No downloads yet — start one from the Downloader page.</td></tr>
            )}
          </tbody>
        </table>
      </div>
    </Layout>
  )
}
