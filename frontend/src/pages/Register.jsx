import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import api from '../api/axios'
import { useAuth } from '../context/AuthContext'

export default function Register() {
  const [form, setForm] = useState({ name: '', email: '', password: '', confirmPassword: '' })
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)
  const { login } = useAuth()
  const navigate = useNavigate()

  const handleChange = (e) => setForm({ ...form, [e.target.name]: e.target.value })

  const handleSubmit = async (e) => {
    e.preventDefault()
    setError('')
    if (form.password !== form.confirmPassword) {
      setError('Passwords do not match')
      return
    }
    setLoading(true)
    try {
      const res = await api.post('/auth/register', form)
      login(res.data)
      navigate('/dashboard')
    } catch (err) {
      setError(err.response?.data?.message || 'Registration failed')
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="auth-page">
      <div className="auth-visual">
        <div className="stream stream-1" />
        <div className="stream stream-2" />
        <div className="stream stream-3" />
        <div className="stream stream-4" />
        <p className="auth-visual-caption">More threads, same file, less waiting.</p>
      </div>
      <form className="auth-card glass" onSubmit={handleSubmit}>
        <h1 className="gradient-text">Create your account</h1>
        <p className="auth-subtitle">Start downloading in parallel in seconds.</p>
        {error && <div className="alert-error">{error}</div>}
        <label>Full name</label>
        <input name="name" placeholder="Alex Morgan" value={form.name} onChange={handleChange} required />
        <label>Email</label>
        <input name="email" type="email" placeholder="you@example.com" value={form.email} onChange={handleChange} required />
        <label>Password</label>
        <input name="password" type="password" placeholder="At least 6 characters" value={form.password} onChange={handleChange} required />
        <label>Confirm password</label>
        <input name="confirmPassword" type="password" placeholder="Repeat password" value={form.confirmPassword} onChange={handleChange} required />
        <button type="submit" className="btn btn-primary" disabled={loading}>
          {loading ? 'Creating account...' : 'Create account'}
        </button>
        <p className="auth-footer">
          Already have an account? <Link to="/login">Sign in</Link>
        </p>
      </form>
    </div>
  )
}
