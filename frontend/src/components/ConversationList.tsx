import { useEffect, useState } from 'react'
import { listUsers, UnauthorizedError } from '../api'
import type { User } from '../types'

interface Props {
  token: string
  selectedUserId: number | null
  onSelectUser: (userId: number) => void
  onLogout: () => void
}

function ConversationList({ token, selectedUserId, onSelectUser, onLogout }: Props) {
  const [search, setSearch] = useState('')
  const [users, setUsers] = useState<User[]>([])

  useEffect(() => {
    let cancelled = false

    async function refresh() {
      try {
        const result = await listUsers(token, search)
        if (!cancelled) setUsers(result)
      } catch (e) {
        // token expired between polls -- same handling as any other 401
        if (e instanceof UnauthorizedError) onLogout()
        else throw e
      }
    }

    refresh()
    // online status is polled, not pushed -- known simplification
    const interval = setInterval(refresh, 4000)
    return () => {
      cancelled = true
      clearInterval(interval)
    }
  }, [token, search, onLogout])

  return (
    <aside className="contacts">
      <div className="contacts__header">
        <input
          className="contacts__search"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
          placeholder="Search people..."
        />
        <button className="contacts__logout" onClick={onLogout}>
          Log out
        </button>
      </div>
      <ul className="contacts__list">
        {users.map((user) => (
          <li key={user.id}>
            <button
              className={`contact${user.id === selectedUserId ? ' contact--selected' : ''}`}
              onClick={() => onSelectUser(user.id)}
            >
              <span className={`contact__dot${user.online ? ' contact__dot--online' : ''}`} />
              {user.username}
            </button>
          </li>
        ))}
      </ul>
    </aside>
  )
}

export default ConversationList
