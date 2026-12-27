import { NavLink, Route, Routes } from 'react-router-dom'
import './App.css'
import { RequireAuth } from './components/RequireAuth'
import { useAuth } from './hooks/authContext'
import { AdminView } from './pages/AdminView'
import { GateView } from './pages/GateView'
import { LoginView } from './pages/LoginView'

function App() {
  const { user, logout } = useAuth()

  return (
    <div className="app">
      <h1>Pysäköintihallinta</h1>
      <nav className="main-nav">
        <NavLink to="/" end>
          Portit
        </NavLink>
        <NavLink to="/admin">Hallinta</NavLink>
        <span className="nav-session">
          {user ? (
            <>
              {user.username}
              <button type="button" onClick={logout}>
                Kirjaudu ulos
              </button>
            </>
          ) : (
            <NavLink to="/login">Kirjaudu</NavLink>
          )}
        </span>
      </nav>
      <Routes>
        <Route path="/" element={<GateView />} />
        <Route path="/login" element={<LoginView />} />
        <Route
          path="/admin"
          element={
            <RequireAuth>
              <AdminView />
            </RequireAuth>
          }
        />
      </Routes>
    </div>
  )
}

export default App
