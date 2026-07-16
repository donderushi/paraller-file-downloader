import { useEffect, useState } from 'react'
import Layout from '../components/Layout'
import api from '../api/axios'

export default function Profile() {
  const [profile, setProfile] = useState({ name: '', email: '' })
  const [currentPassword, setCurrentPassword] = useState('')
  const [newPassword, setNewPassword] = useState('')
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')

  useEffect(() => {
    const load = async () => {
      const res = await api.get('/user/profile')
      setProfile(res.data)
    }
    load()
  }, [])

  const handleSubmit = async (e) => {
    e.preventDefault()
    setError('')
    setMessage('')
    try {
      const res = await api.put('/user/profile', {
        name: profile.name,
        currentPassword,
        newPassword,
      })
      setProfile(res.data)
      setMessage('Profile updated successfully')
      setCurrentPassword('')
      setNewPassword('')
    } catch (err) {
      setError(err.response?.data?.message || 'Update failed')
    }
  }

  return (
    <Layout>
      <div className="glass panel profile-panel">
        <h3>My profile</h3>
        {message && <div className="alert-success">{message}</div>}
        {error && <div className="alert-error">{error}</div>}
        <form onSubmit={handleSubmit} className="profile-form">
          <label>Name</label>
          <input value={profile.name} onChange={(e) => setProfile({ ...profile, name: e.target.value })} />

          <label>Email</label>
          <input value={profile.email} disabled />

          <label>Current password</label>
          <input type="password" value={currentPassword} onChange={(e) => setCurrentPassword(e.target.value)} placeholder="Required to change password" />

          <label>New password</label>
          <input type="password" value={newPassword} onChange={(e) => setNewPassword(e.target.value)} placeholder="Leave blank to keep current password" />

          <button type="submit" className="btn btn-primary">Save changes</button>
        </form>
      </div>
    </Layout>
  )
}
