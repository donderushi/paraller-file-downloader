import { useEffect, useState } from 'react'
import Layout from '../components/Layout'
import api from '../api/axios'

export default function Downloader() {
  const [fileUrl, setFileUrl] = useState('')
  const [threadCount, setThreadCount] = useState(4)
  const [downloads, setDownloads] = useState([])
  const [error, setError] = useState('')
  const [starting, setStarting] = useState(false)

  const loadDownloads = async () => {
    const res = await api.get('/downloads')
    setDownloads(res.data)
  }

  useEffect(() => {
    loadDownloads()
    const interval = setInterval(loadDownloads, 2000)
    return () => clearInterval(interval)
  }, [])

  const handleStart = async (e) => {
    e.preventDefault()
    setError('')
    setStarting(true)
    try {
      await api.post('/downloads', { fileUrl, threadCount: Number(threadCount) })
      setFileUrl('')
      loadDownloads()
    } catch (err) {
      setError(err.response?.data?.message || 'Could not start this download')
    } finally {
      setStarting(false)
    }
  }

  const handleAction = async (id, action) => {
    await api.put(`/downloads/${id}/${action}`)
    loadDownloads()
  }

  const active = downloads.filter((d) => d.status === 'IN_PROGRESS' || d.status === 'PAUSED' || d.status === 'PENDING')

  return (
    <Layout>
      <div className="glass panel">
        <h3>Start a new download</h3>
        {error && <div className="alert-error">{error}</div>}
        <form className="downloader-form" onSubmit={handleStart}>
          <input
            type="url"
            placeholder="https://example.com/file.zip"
            value={fileUrl}
            onChange={(e) => setFileUrl(e.target.value)}
            required
          />
          <select value={threadCount} onChange={(e) => setThreadCount(e.target.value)}>
            {[2, 3, 4, 5, 6, 7, 8].map((n) => (
              <option key={n} value={n}>{n} threads</option>
            ))}
          </select>
          <button type="submit" className="btn btn-primary" disabled={starting}>
            {starting ? 'Starting…' : 'Start download'}
          </button>
        </form>
      </div>

      <div className="glass panel">
        <h3>Active downloads</h3>
        {active.length === 0 && <p className="empty-hint">Nothing running — paste a URL above to begin.</p>}
        {active.map((d) => (
          <div key={d.id} className="download-item">
            <div className="download-item-header">
              <span className="download-file-name">{d.fileName}</span>
              <span className={`badge badge-${d.status.toLowerCase()}`}>{d.status.replace('_', ' ')}</span>
            </div>
            <div className="progress-bar-track">
              <div className="progress-bar-fill" style={{ width: `${d.progress}%` }} />
            </div>
            <div className="download-item-footer">
              <span>{d.progress}% · {d.threadCount} threads</span>
              <div className="download-actions">
                {d.status === 'IN_PROGRESS' && (
                  <button className="btn btn-ghost" onClick={() => handleAction(d.id, 'pause')}>Pause</button>
                )}
                {d.status === 'PAUSED' && (
                  <button className="btn btn-ghost" onClick={() => handleAction(d.id, 'resume')}>Resume</button>
                )}
                <button className="btn btn-danger" onClick={() => handleAction(d.id, 'cancel')}>Cancel</button>
              </div>
            </div>
          </div>
        ))}
      </div>
    </Layout>
  )
}
