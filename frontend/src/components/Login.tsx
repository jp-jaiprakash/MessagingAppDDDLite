import { useState } from 'react'

interface Props {
  onLogin: (username: string) => void
}

function Login({ onLogin }: Props) {
  const [username, setUsername] = useState('')

  return (
    <div className="login">
      <div className="login__panel login__panel--brand">
        <h1>Messaging</h1>
        <p>Real-time 1:1 chat</p>
      </div>
      <div className="login__panel login__panel--form">
        <form
          className="login__form"
          onSubmit={(e) => {
            e.preventDefault()
            if (username.trim()) onLogin(username.trim())
          }}
        >
          <h2>Welcome</h2>
          <input
            autoFocus
            value={username}
            onChange={(e) => setUsername(e.target.value)}
            placeholder="Your name"
          />
          <button type="submit">Log in</button>
        </form>
      </div>
    </div>
  )
}

export default Login
