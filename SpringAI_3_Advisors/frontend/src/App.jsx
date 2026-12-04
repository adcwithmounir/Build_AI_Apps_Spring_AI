import { useState } from 'react'
import TeacherPage from './TeacherPage.jsx'
import StudentChat from './StudentChat.jsx'

export default function App() {
  const [page, setPage] = useState('teacher')

  return (
    <>
      <nav>
        <button onClick={() => setPage('teacher')}>Teacher</button>
        <button onClick={() => setPage('student')}>Student</button>
      </nav>
      {page === 'teacher' ? <TeacherPage /> : <StudentChat />}
    </>
  )
}
