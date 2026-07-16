import { NavLink } from 'react-router-dom'

const links = [
  { to: '/dashboard', label: 'Dashboard', icon: '\u25A6' },
  { to: '/downloader', label: 'Downloader', icon: '\u21E3' },
  { to: '/history', label: 'History', icon: '\u2261' },
  { to: '/profile', label: 'Profile', icon: '\u25CF' },
]

export default function Sidebar() {
  return (
    <aside className="sidebar glass">
      <div className="sidebar-logo">
        <span className="logo-mark">PFD</span>
        <span className="logo-text">Parallel<br />Downloader</span>
      </div>
      <nav className="sidebar-nav">
        {links.map((link) => (
          <NavLink
            key={link.to}
            to={link.to}
            className={({ isActive }) => 'sidebar-link' + (isActive ? ' active' : '')}
          >
            <span className="icon">{link.icon}</span>
            <span>{link.label}</span>
          </NavLink>
        ))}
      </nav>
    </aside>
  )
}
