import { useEffect, useMemo, useState, useRef } from 'react'

const API = 'http://localhost:8080/api'
const STUDENTS = ['Lina', 'Sam']

export default function StudentChat() {
  const [courses, setCourses] = useState([])
  const [courseId, setCourseId] = useState('')
  const [student, setStudent] = useState('Lina')
  const [memory, setMemory] = useState(null)
  const [question, setQuestion] = useState('')
  const [answer, setAnswer] = useState('')
  const [sources, setSources] = useState([])
  const [checked, setChecked] = useState({})
  const [guide, setGuide] = useState(false)
  const [photo, setPhoto] = useState(null)
  const [similar, setSimilar] = useState(null)
  const [waiting, setWaiting] = useState([])
  const [mcpTools, setMcpTools] = useState([])
  const [recording, setRecording] = useState(false)
  const recorder = useRef(null)
  const preview = useMemo(() => photo && URL.createObjectURL(photo), [photo])

  useEffect(() => {
    fetch(`${API}/courses`).then(response => response.json()).then(setCourses)
    fetch(`${API}/mcp/tools`).then(response => response.json()).then(setMcpTools)
  }, [])

  useEffect(() => {
    loadMemory()
  }, [courseId, student])

  async function loadMemory() {
    if (!courseId) return
    const response = await fetch(`${API}/tutor/${courseId}/history?student=${student}`)
    setMemory(await response.json())
  }

  async function forget() {
    await fetch(`${API}/tutor/${courseId}/history?student=${student}`, { method: 'DELETE' })
    setAnswer('')
    loadMemory()
  }

  function send(path) {
    return fetch(`${API}/tutor/${courseId}/${path}`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ text: question, guide, student }),
    })
  }

  async function ask() {
    setAnswer('Bobby is thinking...')
    const found = await (await send('similar')).text()
    setSimilar(found ? JSON.parse(found) : null)
    const reply = await (await send('ask')).json()
    setAnswer(reply.text)
    setWaiting(reply.waiting)
    loadMemory()
  }

  async function askCourse() {
    setSources([])
    setAnswer('Bobby is reading the course...')

    const params = new URLSearchParams({ course: 'special-products', question, student })
    const response = await fetch(`${API}/library/ask?${params}`, { method: 'POST' })

    const reply = await response.json()
    setAnswer(reply.text)
    setSources(reply.sources)
    setChecked(reply)
  }

  async function decide(allow) {
    setWaiting([])
    setAnswer('Bobby is thinking...')
    const response = await fetch(`${API}/tutor/${courseId}/decide?student=${student}&allow=${allow}`, { method: 'POST' })
    setAnswer((await response.json()).text)
    loadMemory()
  }

  async function askLive() {
    setAnswer('')
    const response = await send('stream')
    const reader = response.body.getReader()
    const decoder = new TextDecoder()
    while (true) {
      const { done, value } = await reader.read()
      if (done) break
      setAnswer(previous => previous + decoder.decode(value, { stream: true }))
    }
    loadMemory()
  }

  async function askAboutPhoto() {
    setAnswer('Bobby is looking at your photo...')
    const form = new FormData()
    form.append('text', question)
    form.append('guide', guide)
    form.append('photo', photo)
    const response = await fetch(`${API}/tutor/${courseId}/photo`, { method: 'POST', body: form })
    setAnswer(await response.text())
  }

  async function listen() {
    const response = await fetch(`${API}/voice/speak`, {
      method: 'POST',
      headers: { 'Content-Type': 'text/plain' },
      body: answer,
    })
    const audio = new Audio(URL.createObjectURL(await response.blob()))
    audio.play()
  }

  async function speak() {
    if (recording) {
      recorder.current.stop()
      setRecording(false)
      return
    }
    const stream = await navigator.mediaDevices.getUserMedia({ audio: true })
    const chunks = []
    recorder.current = new MediaRecorder(stream)
    recorder.current.ondataavailable = e => chunks.push(e.data)
    recorder.current.onstop = async () => {
      stream.getTracks().forEach(track => track.stop())
      const form = new FormData()
      form.append('recording', new Blob(chunks, { type: 'audio/webm' }), 'question.webm')
      const response = await fetch(`${API}/voice/transcribe`, { method: 'POST', body: form })
      setQuestion(await response.text())
    }
    recorder.current.start()
    setRecording(true)
  }

  return (
    <main>
      <h1>Study with Bobby</h1>

      <h2>Ask Bobby</h2>
      <p className="mcp-tools">School files, through MCP: {mcpTools.join(', ')}</p>
      <select value={student} onChange={e => setStudent(e.target.value)}>
        {STUDENTS.map(name => <option key={name} value={name}>I am {name}</option>)}
      </select>
      <select value={courseId} onChange={e => setCourseId(e.target.value)}>
        <option value="">Choose a course</option>
        {courses.map(course => (
          <option key={course.id} value={course.id}>{course.title}</option>
        ))}
      </select>
      <textarea value={question} onChange={e => setQuestion(e.target.value)} placeholder="Your question" rows={3} />
      <input type="file" accept="image/png,image/jpeg,image/gif,image/webp,application/pdf"
        onChange={e => setPhoto(e.target.files[0])} />
      {photo?.type.startsWith('image/') && <img className="photo" src={preview} alt="My exercise" />}
      {photo?.type === 'application/pdf' && (
        <iframe className="sheet" src={preview + '#toolbar=0&view=FitH'} title="My homework sheet" />
      )}
      <label className="guide">
        <input type="checkbox" checked={guide} onChange={e => setGuide(e.target.checked)} />
        Guide me step by step (no final answer)
      </label>
      <div className="actions">
        <button onClick={ask}>Ask</button>
        <button onClick={askLive}>Ask live</button>
        <button onClick={askCourse}>Ask the long course</button>
        <button onClick={askAboutPhoto} disabled={!photo}>Ask about my photo</button>
        <button onClick={speak}>{recording ? 'Stop' : 'Speak'}</button>
      </div>

      {similar && (
        <p className="similar">
          A classmate asked something close: "{similar.text}"
          ({Math.round(similar.score * 100)}% similar)
        </p>
      )}
      {waiting.length > 0 && (
        <div className="confirm">
          <p>Bobby wants to run: {waiting.join(', ')}</p>
          <button onClick={() => decide(true)}>Allow</button>
          <button onClick={() => decide(false)}>Deny</button>
        </div>
      )}
      {answer && <p className="bobby">{answer}</p>}
      {checked.rating && checked.text === answer && (
        <p className="rating">Checked by a second model: {checked.rating}/4</p>
      )}
      {sources.length > 0 && (
        <ul className="sources">
          {sources.map(source => <li key={source}>{source}</li>)}
        </ul>
      )}
      {answer && <button onClick={listen}>Listen</button>}

      {memory && (
        <section className="memory">
          <h3>What Bobby remembers ({memory.remembered} of {memory.logged} events)</h3>
          {memory.lines.map((line, i) => (
            <p key={i} className={`from-${line.from}`}>{line.from}: {line.text}</p>
          ))}
          <button onClick={forget}>New conversation</button>
        </section>
      )}
    </main>
  )
}
