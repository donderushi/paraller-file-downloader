import { useEffect, useState } from 'react'
import Layout from '../components/Layout'
import api from '../api/axios'

export default function History() {
  const [downloads, setDownloads] = useState([])

  useEffect(() => {
    const load = async () => {
      const res = await api.get('/downloads')
      setDownloads(res.data)
    }
    load()
  }, [])

  return (
    <Layout>
      <div className="glass panel">
        <h3>Download history</h3>
        <table className="table">
          <thead>
            <tr><th>File</th><th>Threads</th><th>Status</th><th>Size</th><th>Started</th></tr>
          </thead>
          <tbody>
            {downloads.map((d) => (
              <tr key={d.id}>
                <td>{d.fileName}</td>
                <td>{d.threadCount}</td>
                <td><span className={`badge badge-${d.status.toLowerCase()}`}>{d.status.replace('_', ' ')}</span></td>
                <td>{d.totalSize > 0 ? `${(d.totalSize / (1024 * 1024)).toFixed(2)} MB` : '—'}</td>
                <td>{new Date(d.createdAt).toLocaleString()}</td>
              </tr>
            ))}
            {downloads.length === 0 && <tr><td colSpan="5">No history yet.</td></tr>}
          </tbody>
        </table>
      </div>
    </Layout>
  )
}
